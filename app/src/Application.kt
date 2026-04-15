package org.example

import database.CartItems
import database.OrderProducts
import database.Orders
import database.Products
import database.Stock
import database.Users
import database.Warehouse
import database.WarehouseWorker
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.pebble.Pebble
import io.ktor.server.pebble.PebbleContent
import io.ktor.server.response.respond
import io.ktor.server.sessions.SessionTransportTransformerEncrypt
import io.ktor.server.sessions.Sessions
import io.ktor.server.sessions.cookie
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import io.ktor.server.sessions.set
import io.pebbletemplates.pebble.loader.ClasspathLoader
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.security.SecureRandom

import com.stripe.Stripe
import com.stripe.model.PaymentIntent
import com.stripe.param.PaymentIntentCreateParams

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

    Stripe.apiKey = "payment_test"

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
