package org.example

import io.ktor.server.application.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.sessions.*
import java.security.SecureRandom
import io.ktor.server.pebble.*
import io.pebbletemplates.pebble.loader.ClasspathLoader
import io.ktor.util.reflect.typeInfo
import kotlinx.serialization.Serializable

import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

// Tables
import database.OrderProducts
import database.Products
import database.Users
import database.Orders
import database.Warehouse
import database.WarehouseWorker
import database.Stock
import database.CartItems

@Serializable
data class UserSession(val user_id: Int, val username: String, val role: String)

suspend fun ApplicationCall.respondPebble(
    template: String,
    model: Map<String, Any> = emptyMap()
) {

    val session = sessions.get<UserSession>()

    respond(
        PebbleContent(
            template,
            model + mapOf(
                "username" to (session?.username ?: ""),
                "role" to (session?.role ?: "")
            )
        ),
        typeInfo<PebbleContent>()
    )
}

fun Application.module() {

    Database.connect(
        "jdbc:h2:file:./data/test",
        driver = "org.h2.Driver"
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
        CartItems
    )

    // Add balance column for old databases
    try {
        exec("ALTER TABLE users ADD COLUMN balance DOUBLE DEFAULT 0.0")
    } catch (_: Exception) {
        // Ignore if the column already exists
    }

    // Update old order status values to the new enum value
    try {
        exec("UPDATE orders SET status = 'PAID' WHERE status = 'ORDERED'")
    } catch (_: Exception) {
        // Ignore if the table or value does not need updating
    }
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