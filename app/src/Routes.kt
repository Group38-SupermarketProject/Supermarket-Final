package org.example

import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.sessions.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.http.content.*
import database.Users
import java.util.Locale

fun formatMoney(value: Double): String {
    return String.format(Locale.UK, "%.2f", value)
}

fun Application.configureRouting() {

    routing {

        staticResources("/static", "static")

        get("/") {

            val search = call.request.queryParameters["q"] ?: ""
            val results = ProductQueries.searchProducts(search)
            val products = ProductQueries.getAllProducts()

            call.respondPebble(
                "index.peb",
                mapOf(
                    "title" to "Home",
                    "search" to search,
                    "results" to results,
                    "products" to products
                )
            )
        }

        // Product detail page – displays information for a selected product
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

        // Staff page – displays all previous orders for staff users
        get("/Staff") {

            val session = call.sessions.get<UserSession>()

            if (session == null || session.role != "staff") {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need a staff account to view this page"
                    )
                )
                return@get
            }

            val orders = OrderQueries.getAllOrders()

            call.respondPebble(
                "Staff.peb",
                mapOf(
                    "title" to "Staff",
                    "orders" to orders
                )
            )
        }

        // Account page
        get("/Account") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to view account"
                    )
                )
                return@get
            }

            val customer_details = UserQueries.getUserDetails(session.user_id)[0]
            val orders = OrderQueries.getOrdersForUser(session.user_id)

            call.respondPebble(
                "Account.peb",
                mapOf(
                    "customer_details" to customer_details,
                    "orders" to orders,
                    "balance_display" to formatMoney(customer_details.balance),
                    "title" to "Account"
                )
            )
        }

        // Cart page – displays the current logged-in user's shopping cart
        get("/Cart") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to view cart"
                    )
                )
                return@get
            }

            val cartItems = CartQueries.getCartItems(session.user_id)
            val total = CartQueries.getCartTotal(session.user_id)

            call.respondPebble(
                "Cart.peb",
                mapOf(
                    "title" to "Cart",
                    "cartItems" to cartItems,
                    "total" to total
                )
            )
        }

        // Checkout page – displays cart summary, current balance and payment options
        get("/Checkout") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to checkout"
                    )
                )
                return@get
            }

            val cartItems = CartQueries.getCartItems(session.user_id)
            val total = CartQueries.getCartTotal(session.user_id)
            val balance = UserQueries.getUserBalance(session.user_id)

            call.respondPebble(
                "Checkout.peb",
                mapOf(
                    "title" to "Checkout",
                    "cartItems" to cartItems,
                    "total" to total,
                    "balance" to balance,
                    "total_display" to formatMoney(total),
                    "balance_display" to formatMoney(balance),
                    "remaining_display" to formatMoney(balance - total),
                    "message" to "",
                    "error" to ""
                )
            )
        }

        // Add product to cart – requires login and stores the product in the user's cart
        post("/add-to-cart") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to use cart"
                    )
                )
                return@post
            }

            val params = call.receiveParameters()
            val productId = params["product_id"]?.toIntOrNull()

            if (productId != null) {
                CartQueries.addToCart(session.user_id, productId)
            }

            call.respondRedirect("/Cart")
        }

        // Remove an item completely from the cart
        post("/remove-from-cart") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to use cart"
                    )
                )
                return@post
            }

            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.removeCartItem(cartItemId)
            }

            call.respondRedirect("/Cart")
        }

        // Increase the quantity of an item in the cart
        post("/increase-quantity") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to use cart"
                    )
                )
                return@post
            }

            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.increaseQuantity(cartItemId)
            }

            call.respondRedirect("/Cart")
        }

        // Decrease the quantity of an item in the cart (removes item if quantity becomes zero)
        post("/decrease-quantity") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to use cart"
                    )
                )
                return@post
            }

            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.decreaseQuantity(cartItemId)
            }

            call.respondRedirect("/Cart")
        }

        // Top up balance using a virtual bank card
        post("/topup") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to checkout"
                    )
                )
                return@post
            }

            val params = call.receiveParameters()
            val cardNumber = params["card_number"]?.trim() ?: ""
            val selectedAmount = params["amount"]?.toDoubleOrNull()
            val customAmount = params["custom_amount"]?.toDoubleOrNull()

            val amount = customAmount ?: selectedAmount ?: 0.0

            val cartItems = CartQueries.getCartItems(session.user_id)
            val total = CartQueries.getCartTotal(session.user_id)
            val currentBalance = UserQueries.getUserBalance(session.user_id)

            if (!cardNumber.matches(Regex("\\d{16}"))) {
                call.respondPebble(
                    "Checkout.peb",
                    mapOf(
                        "title" to "Checkout",
                        "cartItems" to cartItems,
                        "total" to total,
                        "balance" to currentBalance,
                        "total_display" to formatMoney(total),
                        "balance_display" to formatMoney(currentBalance),
                        "remaining_display" to formatMoney(currentBalance - total),
                        "message" to "",
                        "error" to "Card number must be 16 digits"
                    )
                )
                return@post
            }

            if (amount <= 0.0) {
                call.respondPebble(
                    "Checkout.peb",
                    mapOf(
                        "title" to "Checkout",
                        "cartItems" to cartItems,
                        "total" to total,
                        "balance" to currentBalance,
                        "total_display" to formatMoney(total),
                        "balance_display" to formatMoney(currentBalance),
                        "remaining_display" to formatMoney(currentBalance - total),
                        "message" to "",
                        "error" to "Please select or enter a valid top up amount"
                    )
                )
                return@post
            }

            UserQueries.topUpBalance(session.user_id, amount)
            val updatedBalance = UserQueries.getUserBalance(session.user_id)

            call.respondPebble(
                "Checkout.peb",
                mapOf(
                    "title" to "Checkout",
                    "cartItems" to cartItems,
                    "total" to total,
                    "balance" to updatedBalance,
                    "total_display" to formatMoney(total),
                    "balance_display" to formatMoney(updatedBalance),
                    "remaining_display" to formatMoney(updatedBalance - total),
                    "message" to "Top up successful",
                    "error" to ""
                )
            )
        }

        // Payment submission – only creates an order after successful payment
        post("/pay") {

            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to checkout"
                    )
                )
                return@post
            }

            val products = CartQueries.getCartItems(session.user_id)
            val total = CartQueries.getCartTotal(session.user_id)
            val currentBalance = UserQueries.getUserBalance(session.user_id)

            if (products.isEmpty()) {
                call.respondPebble(
                    "Checkout.peb",
                    mapOf(
                        "title" to "Checkout",
                        "cartItems" to products,
                        "total" to total,
                        "balance" to currentBalance,
                        "total_display" to formatMoney(total),
                        "balance_display" to formatMoney(currentBalance),
                        "remaining_display" to formatMoney(currentBalance - total),
                        "message" to "",
                        "error" to "Your cart is empty"
                    )
                )
                return@post
            }

            val paymentSuccessful = UserQueries.deductBalance(session.user_id, total)

            if (!paymentSuccessful) {
                val latestBalance = UserQueries.getUserBalance(session.user_id)

                call.respondPebble(
                    "Checkout.peb",
                    mapOf(
                        "title" to "Checkout",
                        "cartItems" to products,
                        "total" to total,
                        "balance" to latestBalance,
                        "total_display" to formatMoney(total),
                        "balance_display" to formatMoney(latestBalance),
                        "remaining_display" to formatMoney(latestBalance - total),
                        "message" to "",
                        "error" to "Balance is insufficient, please top up first"
                    )
                )
                return@post
            }

            val order_id: Int = OrderQueries.createNewOrder(session.user_id)

            for (product in products) {
                for (i in 1..product.quantity) {
                    OrderQueries.addProductOrder(order_id, product.product_id)
                }
                CartQueries.removeCartItem(product.cart_item_id)
            }

            call.respondRedirect("/Account")
        }

        // Login page
        get("/Login") {
            call.respondPebble("Login.peb", mapOf("title" to "Login"))
        }

        // Sign-up page
        get("/SignUp") {
            call.respondPebble("SignUp.peb", mapOf("title" to "SignUp"))
        }

        // Logout – clears the session and returns to the homepage
        get("/logout") {
            call.sessions.clear<UserSession>()
            call.respondPebble("index.peb", mapOf("title" to "Home"))
        }

        // Login submission – verifies credentials and creates a user session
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

        // Sign-up submission – creates a new user account and logs them in
        post("/signup") {

            val params = call.receiveParameters()
            val signupUsername = params["signup_username"] ?: ""
            val signupPassword = params["signup_password"] ?: ""
            val confirmPassword = params["confirm_password"] ?: ""
            val signupEmail = params["signup_email"] ?: ""
            val forename = params["forename"] ?: ""
            val surname = params["surname"] ?: ""
            val address = params["address"] ?: ""
            val phone_number = params["phone_number"] ?: ""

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

            val userId = UserQueries.createUser(
                signupUsername,
                signupPassword,
                signupEmail,
                forename,
                surname,
                address,
                phone_number
            )

            call.sessions.set(UserSession(userId, signupUsername, "customer"))
            call.respondRedirect("/")
        }
    }
}