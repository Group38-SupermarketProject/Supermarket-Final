package org.example

import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.http.content.*
import database.Users

fun Application.configureRouting() {

    routing {

        staticResources("/static", "static")

        val fixedCustomerId = 1

        get("/") {
            call.respondPebble("index.peb", mapOf("title" to "Home"))
        }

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

        get("/Staff") {
            call.respondPebble("Staff.peb", mapOf("title" to "Staff"))
        }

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

        get("/Cart") {
            val cartItems = CartQueries.getCartItems(fixedCustomerId)
            val total = CartQueries.getCartTotal(fixedCustomerId)

            call.respondPebble(
                "Cart.peb",
                mapOf(
                    "title" to "Cart",
                    "cartItems" to cartItems,
                    "total" to total
                )
            )
        }

        post("/add-to-cart") {
            val params = call.receiveParameters()
            val productId = params["product_id"]?.toIntOrNull()

            if (productId != null) {
                CartQueries.addToCart(fixedCustomerId, productId)
            }

            call.respondRedirect("/Cart")
        }

        post("/remove-from-cart") {
            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.removeCartItem(cartItemId)
            }

            call.respondRedirect("/Cart")
        }

        post("/increase-quantity") {
            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.increaseQuantity(cartItemId)
            }

            call.respondRedirect("/Cart")
        }

        post("/decrease-quantity") {
            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.decreaseQuantity(cartItemId)
            }

            call.respondRedirect("/Cart")
        }

        get("/Login") {
            call.respondPebble("Login.peb", mapOf("title" to "Login"))
        }

        get("/SignUp") {
            call.respondPebble("SignUp.peb", mapOf("title" to "SignUp"))
        }

        get("/logout") {
            call.sessions.clear<UserSession>()
            call.respondPebble("index.peb", mapOf("title" to "Home"))
        }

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