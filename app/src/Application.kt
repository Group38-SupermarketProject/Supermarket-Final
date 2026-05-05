package org.example

import database.CartItems
import database.Comments
import database.OrderProducts
import database.Orders
import database.PasswordTokens
import database.Products
import database.Stock
import database.Users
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

/**
 * Represents a logged in user's session.
 *
 * @property user_id The unique ID of the logged-in user.
 * @property username The username used to log in by the user.
 * @property role The user's role (e.g., "admin", "customer") used for authorization checks.
 */
@Serializable
data class UserSession(val user_id: Int, val username: String, val role: String)

/**
 * Stores the cart_id relevant for the current session
 *
 * This session allows a cart to be stored for users not logged in yet
 *
 * @property cart_id A unique string identifying the cart in the database.
 */
@Serializable
data class CartSession(val cart_id: String)

/**
 * Renders a Pebble template and gets session-based values stored in cookies.
 *
 * @param template The name of the Pebble template to render (e.g., "index.peb").
 * @param model A map of values passed to the template.
 */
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

/**
 * Represents a customer's account information from the database.
 *
 * This is typically used when displaying account details
 */
data class CustomerData(
    val user_id: Int,
    val username: String,
    val firstname: String,
    val lastname: String,
    val email_address: String,
    val address: String,
    val phone_number: String,
)

/**
 * Configures the Ktor application.
 *
 * - Connects to the H2 database and creates the tables of our database
 * - Installs encrypted cookie-based sessions for user and cart tracking.
 * - Configures Pebble
 * - Prepared routing
 *
 * It is invoked automatically by Ktor when the server starts.
 */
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
            Stock,
            CartItems,
            Comments,
            PasswordTokens,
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
        cookie<CartSession>("CART_SESSION") {
            cookie.path = "/"
            transform(SessionTransportTransformerEncrypt(encryptionKey, signKey))
        }
    }

    install(Pebble) {
        loader(ClasspathLoader().apply { prefix = "templates" })
    }

    configureRouting()
}

/**
 * Entry point of the application.
 *
 * Starts the server on port 8080
 */
fun main() {
    embeddedServer(Netty, port = 8080) {
        module()
    }.start(wait = true)
}
