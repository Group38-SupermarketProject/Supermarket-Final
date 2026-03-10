package org.example

import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.http.content.* 
import database.Users
import database.Products
import database.Orders
import org.example.UserSession

fun Application.configureRouting() {

    routing {

        // Static files
        staticResources("/static", "static")

        // Home page
        get("/") {
            //ApiFunction.ApiToDatabase()
            call.respondPebble("index.peb", mapOf("title" to "Home"))
        }

        // Search
        get("/Search") {
            val search = call.request.queryParameters["q"] ?: ""

            val results = ProductQueries.searchProducts(search)

            call.respondPebble(
                "Search.peb",
                mapOf(
                    "title" to "Search",
                    "search" to search,
                    "results" to results
                )
            )
        }

        // Product page
        get("/Product") {
            val productId = call.request.queryParameters["product_id"]?.toIntOrNull()

            if (productId == null) {
                call.respondPebble("index.peb", mapOf("title" to "Home"))
                return@get
            }

            val product = ProductQueries.getProduct(productId)

            if (product != null) {
                call.respondPebble(
                    "Product.peb",
                    mapOf(
                        "product" to product,
                        "title" to "Product"
                    )
                )
            } else {
                call.respondPebble("index.peb", mapOf("title" to "Home"))
            }
        }

        // Staff page
        get("/Staff") {
            call.respondPebble("Staff.peb", mapOf("title" to "Staff"))
        }

        // Orders page
        get("/Orders") {
            val session = call.sessions.get<UserSession>()
            if (session != null) {
                val orders = OrderQueries.getOrdersForUser(session.user_id)
                call.respondPebble(
                    "Orders.peb",
                    mapOf(
                        "orders" to orders,
                        "title" to "Orders"
                    )
                )
            } else {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to view orders"
                    )
                )
            }
        }

        // Checkout page - TODO
        get("/Checkout") {
            call.respondPebble("Checkout.peb", mapOf("title" to "Checkout"))
        }

        // Login page
        get("/Login") {
            call.respondPebble("Login.peb", mapOf("title" to "Login"))
        }

        // SignUp page
        get("/SignUp") {
            call.respondPebble("SignUp.peb", mapOf("title" to "SignUp"))
        }

        // Logout
        get("/logout") {
            call.sessions.clear<UserSession>()
            call.respondPebble("index.peb", mapOf("title" to "Home"))
        }

        // Login POST
        post("/login") {
            val params = call.receiveParameters()
            val username = params["username"] ?: ""
            val password = params["password"] ?: ""

            val user = UserQueries.login(username, password)

            if (user != null) {
                call.sessions.set(
                    UserSession(
                        user[Users.user_id],
                        username.lowercase(),
                        user[Users.role]
                    )
                )
                call.respondRedirect("/")
            } else {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Invalid username or password"
                    )
                )
            }
        }

        // SignUp POST
        post("/signup") {
            val params = call.receiveParameters()
            val signupUsername = params["signup_username"] ?: ""
            val signupPassword = params["signup_password"] ?: ""
            val confirmPassword = params["confirm_password"] ?: ""
            val signupEmail = params["signup_email"] ?: ""

            if (signupPassword != confirmPassword) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Passwords do not match")
                )
                return@post
            }

            if (UserQueries.userExists(signupUsername, signupEmail)) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Username or e-mail already exists")
                )
                return@post
            }

            val userId = UserQueries.createUser(signupUsername, signupPassword, signupEmail)

            call.sessions.set(UserSession(userId, signupUsername, "customer"))
            call.respondRedirect("/")
        }
    }
}
