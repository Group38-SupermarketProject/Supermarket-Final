package org.example

import database.CartItems
import database.OrderData
import database.OrderProducts
import database.Orders
import database.ProductData
import database.Products
import database.Stock
import database.Users
import database.Warehouse
import database.WarehouseOrderData
import database.WarehouseProductData
import database.WarehouseWorker
import io.ktor.server.application.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.pebble.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.*
import io.pebbletemplates.pebble.loader.ClasspathLoader
import java.security.SecureRandom
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

@Serializable
data class UserSession(val user_id: Int, val username: String, val role: String)

suspend fun ApplicationCall.respondPebble(
    template: String,
    model: Map<String, Any> = emptyMap(),
) {
    val session = sessions.get<UserSession>()

    respond(
        PebbleContent(
            template,
            model + mapOf(
                "username" to (session?.username ?: ""),
                "role" to (session?.role ?: ""),
            ),
        ),
    )
}

// Data classes
data class CustomerData(
    val user_id: Int,
    val username: String,
    val firstname: String,
    val lastname: String,
    val email_address: String,
    val address: String,
    val phone_number: String,
)

fun Application.module() {
    Database.connect(
        "jdbc:h2:file:./data/test",
        driver = "org.h2.Driver",
    )

    transaction {
        SchemaUtils.create(
            OrderProducts,
            Users,
            Products,
            Orders,
            Warehouse,
            WarehouseWorker,
            Stock,
            CartItems,
        )
    }

    val secureRandom = SecureRandom()
    val encryptionKey = ByteArray(16).also { secureRandom.nextBytes(it) }
    val signKey = ByteArray(16).also { secureRandom.nextBytes(it) }

    install(Sessions) {
        cookie<UserSession>("USER_SESSION") {
            cookie.path = "/"
            transform(SessionTransportTransformerEncrypt(encryptionKey, signKey))
        }
    }

    install(Pebble) {
        loader(ClasspathLoader().apply { prefix = "templates" })
    }

    configureRouting()
}

fun main() {
    embeddedServer(Netty, port = 8080) {
        module()
    }.start(wait = true)
}
