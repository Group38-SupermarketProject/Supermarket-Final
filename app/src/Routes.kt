package org.example
import com.password4j.Password
import database.Users
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.http.content.staticResources
import io.ktor.server.request.receiveParameters
import io.ktor.server.request.receiveText
import io.ktor.server.response.header
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.sessions.clear
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import io.ktor.server.sessions.set
import java.awt.Color
import java.util.Base64
import java.util.UUID

// Helper functions for account detail validation:
fun passwordValidation(password: String): Boolean {
    return password.length >= 12 &&
        password.any { it.isDigit() } &&
        password.any { it.isLowerCase() } &&
        password.any { it.isUpperCase() } &&
        password.any { !it.isLetterOrDigit() }
}

fun emailValidation(email: String): Boolean {
    return "@" in email &&
        "." in email &&
        email.length >= 3
}

fun phoneNumberValidation(phone_number: String): Boolean {
    return phone_number.length >= 4 &&
        phone_number.length <= 15 &&
        phone_number.all { it.isDigit() }
}

/**
 * Defines all HTTP routes for the application, including:
 * - Homepage and product browsing
 * - Account management (login, signup, profile editing)
 * - Shopping cart operations
 * - Checkout and payment
 * - Marketing and warehouse dashboards
 */
fun Application.configureRouting() {
    routing {
        staticResources("/static", "static")

        get("/") {
            GenerateDatabase.generateDB()
            val search = call.request.queryParameters["q"] ?: ""
            val results = ProductQueries.searchProducts(search) // Provides search results

            val ordered_products = SalesFunctions.getFilterSalesData("sales")
            val trending = SalesFunctions.getTrendingSales(ordered_products).take(4)
            val trending_products = trending.map { (sales_data, score) ->
                ProductQueries.getProduct(sales_data.product_id)
            }

            val products = ProductQueries.getAllProducts() // Provides defualt list for users when not searching
            call.respondPebble(
                "index.peb",
                mapOf(
                    "title" to "Home",
                    "trending_products" to trending_products,
                    "search" to search,
                    "results" to results,
                    "products" to products,
                ),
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
                        "title" to "Product",
                    ),
                )
            } else {
                call.respondPebble("index.peb", mapOf("title" to "Home"))
            }
        }

        // Account page
        get("/Account") {
            val session = call.sessions.get<UserSession>()
            if (session != null) {
                val error = call.request.queryParameters["error"] ?: ""
                val edit = call.request.queryParameters["edit"] == "true"
                val role = session.role
                val customer_details = UserQueries.getUserDetails(session.user_id)[0]
                val orders = OrderQueries.getOrdersForUser(session.user_id)
                call.respondPebble(
                    "Account.peb",
                    mapOf(
                        "customer_details" to customer_details,
                        "orders" to orders,
                        "title" to "Account",
                        "error" to error,
                        "role" to role,
                        "edit" to edit,
                    ),
                )
            }
        }

        post("/Modify-account") {
            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondRedirect("/Login")
                return@post
            }

            val userDetails = UserQueries.getUserDetails(session.user_id)[0]
            val role = session.role
            val userId = userDetails.user_id
            val username = userDetails.username

            if (userDetails == null) {
                call.respondRedirect("/Login")
                return@post
            }

            val user = UserQueries.login(username)

            val params = call.receiveParameters()
            // val password = params["password"] ?: ""
            val new_username = params["username"] ?: username
            val new_email_address = params["email"] ?: userDetails.email_address
            val new_firstname = params["first_name"] ?: userDetails.firstname
            val new_lastname = params["last_name"] ?: userDetails.lastname
            val new_address = params["address"] ?: userDetails.address
            val new_phone_number = params["phone_number"] ?: userDetails.phone_number

            if (user == null) {
                call.respondRedirect("/Login")
                return@post
            }

            // If user modifies a detail to have no content
            if (new_username.isNullOrBlank() ||
                new_email_address.isNullOrBlank() ||
                new_firstname.isNullOrBlank() ||
                new_lastname.isNullOrBlank() ||
                new_address.isNullOrBlank() ||
                new_phone_number.isNullOrBlank()
            ) {
                when (role) {
                    "customer" -> call.respondRedirect("/Account?edit=true&error=empty_fields")
                    "marketing" -> call.respondRedirect("/MarketingAccount?edit=true&error=empty_fields")
                    "warehouse" -> call.respondRedirect("/WarehouseAccount?edit=true&error=empty_fields")
                    "manager" -> call.respondRedirect("/WarehouseAccount?edit=true&error=empty_fields")
                    else -> call.respondRedirect("/Login")
                }
                return@post
            }

            val allUserDetails = UserQueries.getUserDetails(userId)[0]

            if ((allUserDetails.email_address != new_email_address) && UserQueries.userExists("", new_email_address)) {
                when (role) {
                    "customer" -> call.respondRedirect("/Account?edit=true&error=details_taken")
                    "marketing" -> call.respondRedirect("/MarketingAccount?edit=true&error=details_taken")
                    "warehouse" -> call.respondRedirect("/WarehouseAccount?edit=true&error=details_taken")
                    "manager" -> call.respondRedirect("/WarehouseAccount?edit=true&error=details_taken")
                    else -> call.respondRedirect("/Login")
                }
                return@post
            }

            if ((allUserDetails.username != new_username) && UserQueries.userExists(new_username, "")) {
                when (role) {
                    "customer" -> call.respondRedirect("/Account?edit=true&error=details_taken")
                    "marketing" -> call.respondRedirect("/MarketingAccount?edit=true&error=details_taken")
                    "warehouse" -> call.respondRedirect("/WarehouseAccount?edit=true&error=details_taken")
                    "manager" -> call.respondRedirect("/WarehouseAccount?edit=true&error=details_taken")
                    else -> call.respondRedirect("/Login")
                }
                return@post
            }

            // If a user modifies their email to be invalid
            if (!emailValidation(new_email_address)) {
                when (role) {
                    "customer" -> call.respondRedirect("/Account?edit=true&error=invalid_email")
                    "marketing" -> call.respondRedirect("/MarketingAccount?edit=true&error=invalid_email")
                    "warehouse" -> call.respondRedirect("/WarehouseAccount?edit=true&error=invalid_email")
                    "manager" -> call.respondRedirect("/WarehouseAccount?edit=true&error=invalid_email")
                    else -> call.respondRedirect("/Login")
                }
                return@post
            }

            if (!phoneNumberValidation(new_phone_number)) {
                when (role) {
                    "customer" -> call.respondRedirect("/Account?edit=true&error=invalid_phone_number")
                    "marketing" -> call.respondRedirect("/MarketingAccount?edit=true&error=invalid_phone_number")
                    "warehouse" -> call.respondRedirect("/WarehouseAccount?edit=true&error=invalid_phone_number")
                    "manager" -> call.respondRedirect("/WarehouseAccount?edit=true&error=invalid_phone_number")
                    else -> call.respondRedirect("/Login")
                }
                return@post
            }

            // Change the values of any account details entered
            UserQueries.updateUser(
                userId,
                new_username,
                new_email_address,
                new_firstname,
                new_lastname,
                new_address,
                new_phone_number,
            )

            // So the session doesn't expire if one of the details change
            call.sessions.set(
                UserSession(
                    userId,
                    new_username,
                    role,
                ),
            )

            when (role) {
                "customer" -> call.respondRedirect("/Account")
                "marketing" -> call.respondRedirect("/MarketingAccount")
                "warehouse" -> call.respondRedirect("/WarehouseAccount")
                "manager" -> call.respondRedirect("/WarehouseAccount")
                else -> call.respondRedirect("/Login")
            }
            return@post

        /* Uncomment this once you are able to edit the other detials first
            // Use this for password changing
            val valid = Password.check(password, user[Users.password]).withScrypt()

            // Send user back to correct type of account page
            if (!valid) {
                when (role) {
                    "customer" -> call.respondRedirect("/Account?error=incorrect_password")
                    "marketing" -> call.respondRedirect("/MarketingAccount?error=incorrect_password")
                    "warehouse" -> call.respondRedirect("/WarehouseAccount?error=incorrect_password")
                    "manager" -> call.respondRedirect("/WarehouseAccount?error=incorrect_password")
                    else -> call.respondRedirect("/Login")
                }
                return@post
            } */
        }

        get("/MarketingAccount") {
            val session = call.sessions.get<UserSession>()
            if (session != null) {
                val error = call.request.queryParameters["error"] ?: ""
                val edit = call.request.queryParameters["edit"] == "true"
                val role = session.role
                val marketing_details = UserQueries.getUserDetails(session.user_id)[0]
                call.respondPebble(
                    "MarketingAccount.peb",
                    mapOf(
                        "marketing_details" to marketing_details,
                        "title" to "Account",
                        "error" to error,
                        "role" to role,
                        "edit" to edit,
                    ),
                )
            }
        }

        get("/WarehouseAccount") {
            val session = call.sessions.get<UserSession>()
            if (session != null) {
                val error = call.request.queryParameters["error"] ?: ""
                val edit = call.request.queryParameters["edit"] == "true"
                val role = session.role
                val warehouse_details = UserQueries.getUserDetails(session.user_id)[0]
                call.respondPebble(
                    "WarehouseAccount.peb",
                    mapOf(
                        "warehouse_details" to warehouse_details,
                        "title" to "Account",
                        "error" to error,
                        "role" to role,
                        "edit" to edit,
                    ),
                )
            }
        }

        post("/Account-deletion") {
            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondRedirect("/Login")
                return@post
            }

            val params = call.receiveParameters()
            val password = params["password"] ?: ""

            val role = session.role
            val userId = session.user_id
            val username = session.username
            val user = UserQueries.login(username)

            if (user == null) {
                call.respondRedirect("/Login")
                return@post
            }

            val valid = Password.check(password, user[Users.password]).withScrypt()

            // Send user back to correct type of account page
            if (!valid) {
                when (role) {
                    "customer" -> call.respondRedirect("/Account?error=incorrect_password")
                    "marketing" -> call.respondRedirect("/MarketingAccount?error=incorrect_password")
                    "warehouse" -> call.respondRedirect("/WarehouseAccount?error=incorrect_password")
                    "manager" -> call.respondRedirect("/WarehouseAccount?error=incorrect_password")
                    else -> call.respondRedirect("/Login")
                }
                return@post
            }

            CartQueries.clearCart(userId)
            CommentsQueries.clearUserComments(userId)
            UserQueries.deleteUser(userId)

            call.sessions.clear<UserSession>()
            call.respondRedirect("/")
        }

        // Cart page – displays the current logged-in user's shopping cart
        get("/Cart") {
            val userSession = call.sessions.get<UserSession>()
            var cartSession = call.sessions.get<CartSession>()

            if (cartSession == null) {
                cartSession = CartSession(UUID.randomUUID().toString())
                call.sessions.set(cartSession)
            }

            val cartItems = CartQueries.getCartItems(
                userSession?.user_id,
                cartSession.cart_id,
            )
            val total = CartQueries.getCartTotal(
                userSession?.user_id,
                cartSession.cart_id,
            )

            val cart_product_ids = cartItems.map { it.product_id }

            if (cart_product_ids.isEmpty()) {
                call.respondPebble(
                    "Cart.peb",
                    mapOf(
                        "title" to "Cart",
                        "cartItems" to emptyList<Map<String, Any>>(),
                        "total" to String.format("%.2f", total),
                    ),
                )
                return@get
            }

            val order_ids = OrderQueries.getOrderContaining(cart_product_ids)
            val product_ids = OrderQueries.getProductsForOrders(order_ids)

            val common_products = product_ids
                .filter { it !in cart_product_ids }
                .groupingBy { it }
                .eachCount()

            val recommended_id = common_products.maxByOrNull { it.value }

            if (recommended_id != null) {
                val recommendation = ProductQueries.getProduct(recommended_id.key)
                if (recommendation != null) {
                    call.respondPebble(
                        "Cart.peb",
                        mapOf(
                            "title" to "Cart",
                            "cartItems" to cartItems.map { item ->
                                mapOf(
                                    "cart_item_id" to (item.cart_item_id ?: 0),
                                    "product_name" to item.product_name,
                                    "price" to String.format("%.2f", item.price),
                                    "quantity" to item.quantity,
                                    "subtotal" to String.format("%.2f", item.subtotal),
                                    "image_path" to item.image_path,
                                    "description" to item.description,
                                )
                            },
                            "total" to String.format("%.2f", total),
                            "recommendation" to recommendation,
                        ),
                    )
                    return@get
                }
            }

            call.respondPebble(
                "Cart.peb",
                mapOf(
                    "title" to "Cart",
                    "cartItems" to cartItems.map { item ->
                        mapOf(
                            "cart_item_id" to (item.cart_item_id ?: 0),
                            "product_name" to item.product_name,
                            "price" to String.format("%.2f", item.price),
                            "quantity" to item.quantity,
                            "subtotal" to String.format("%.2f", item.subtotal),
                            "image_path" to item.image_path,
                            "description" to item.description,
                        )
                    },
                    "total" to String.format("%.2f", total),
                ),
            )
        }

        // Add product to cart – requires login and stores the product in the user's cart
        post("/add-to-cart") {
            val userSession = call.sessions.get<UserSession>()
            var cartSession = call.sessions.get<CartSession>()

            if (cartSession == null) {
                cartSession = CartSession(UUID.randomUUID().toString())
                call.sessions.set(cartSession)
            }

            val params = call.receiveParameters()
            val productId = params["product_id"]?.toIntOrNull()

            if (productId != null) {
                CartQueries.addToCart(
                    userSession?.user_id,
                    cartSession.cart_id,
                    productId,
                )
            }

            call.respondRedirect("/Cart")
        }

        // Remove an item completely from the cart
        post("/remove-from-cart") {
            val userSession = call.sessions.get<UserSession>()
            var cartSession = call.sessions.get<CartSession>()

            if (cartSession == null) {
                cartSession = CartSession(UUID.randomUUID().toString())
                call.sessions.set(cartSession)
            }

            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.removeCartItem(
                    userSession?.user_id,
                    cartSession.cart_id,
                    cartItemId,
                )
            }
            call.respondRedirect("/Cart")
        }

        // Increase the quantity of an item in the cart
        post("/increase-quantity") {
            val userSession = call.sessions.get<UserSession>()
            var cartSession = call.sessions.get<CartSession>()

            if (cartSession == null) {
                cartSession = CartSession(UUID.randomUUID().toString())
                call.sessions.set(cartSession)
            }

            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.increaseQuantity(
                    userSession?.user_id,
                    cartSession.cart_id,
                    cartItemId,
                )
            }
            call.respondRedirect("/Cart")
        }

        // Decrease the quantity of an item in the cart (removes item if quantity becomes zero)
        post("/decrease-quantity") {
            val userSession = call.sessions.get<UserSession>()
            var cartSession = call.sessions.get<CartSession>()

            if (cartSession == null) {
                cartSession = CartSession(UUID.randomUUID().toString())
                call.sessions.set(cartSession)
            }

            val params = call.receiveParameters()
            val cartItemId = params["cart_item_id"]?.toIntOrNull()

            if (cartItemId != null) {
                CartQueries.decreaseQuantity(
                    userSession?.user_id,
                    cartSession.cart_id,
                    cartItemId,
                )
            }

            call.respondRedirect("/Cart")
        }

        post("/checkout") {
            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Please sign in to checkout",
                        "redirectPage" to "cart",
                    ),
                )
                return@post
            }

            val cartItems = CartQueries.getCartItems(session.user_id, "")

            if (cartItems.isEmpty()) {
                call.respondRedirect("/Cart")
                return@post
            }

            val totalInPence = cartItems.sumOf { it.price * it.quantity } * 100

            val paymentIntent = StripePayments.createPaymentIntent(totalInPence.toLong())

            call.respondPebble(
                "Payment.peb",
                mapOf(
                    "title" to "Payment",
                    "clientSecret" to paymentIntent.clientSecret,
                    "paymentIntentId" to paymentIntent.id,
                    "publishableKey" to "pk_test_51TMSaADbWEjONSdMtlJSzC3fsjQajPpTPOBFx5kMXxHxkyfxoVTvey4LM7U9xMWCEs1m4gQOTIpa0rfSI0VYY4LM00HXqqJI7P",
                ),
            )
        }

        post("/finalise-order") {
            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondText("Not logged in", status = HttpStatusCode.Unauthorized)
                return@post
            }

            val paymentIntent_id = call.receiveText().trim()

            if (paymentIntent_id.isBlank()) {
                call.respondText("Missing payment Intent Id", status = HttpStatusCode.BadRequest)
                return@post
            }

            val paymentIntent = StripePayments.getPaymentIntent(paymentIntent_id)

            if (paymentIntent.status != "succeeded") {
                call.respondText("Payment not completed", status = HttpStatusCode.BadRequest)
                return@post
            }

            val order_id = OrderQueries.createNewOrder(session.user_id, paymentIntent_id)

            val products = CartQueries.getCartItems(session.user_id, "logged-in-user")

            for (product in products) {
                for (i in 1..product.quantity) {
                    OrderQueries.addProductOrder(order_id, product.product_id)
                }
                CartQueries.removeCartItem(
                    session.user_id,
                    "logged-in-user",
                    product.cart_item_id ?: 0,
                )
            }

            call.respondText("OK", status = HttpStatusCode.OK)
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
            call.respondRedirect("/")
        }

        // Login submission – verifies credentials and creates a user session
        post("/login") {
            val params = call.receiveParameters()
            val username = params["username"] ?: ""
            val password = params["password"] ?: ""
            val redirectPage = params["redirectPage"] ?: ""

            val user = UserQueries.login(username)

            if (user != null) {
                val result = Password.check(password, user[Users.password]).withScrypt()

                if (result) {
                    val userId = user[Users.user_id]
                    val role = user[Users.role]

                    val cartSession = call.sessions.get<CartSession>()

                    call.sessions.set(
                        UserSession(
                            userId,
                            username.lowercase(),
                            role,
                        ),
                    )

                    if (cartSession != null) {
                        CartQueries.mergeGuestCartToUser(cartSession.cart_id, userId)
                    }

                    if (role == "customer") {
                        if (redirectPage == "cart") {
                            call.respondRedirect("/Cart")
                            return@post
                        } else {
                            call.respondRedirect("/Account")
                        }
                    } else if (role == "warehouse" || role == "manager") {
                        call.respondRedirect("/Warehouse")
                    } else if (role == "marketing") {
                        call.respondRedirect("/Marketing")
                    }
                } else {
                    call.respondPebble(
                        "Login.peb",
                        mapOf(
                            "title" to "Login",
                            "error" to "Invalid username or password",
                        ),
                    )
                }
            } else {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Invalid username or password",
                    ),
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

            if (!passwordValidation(signupPassword)) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Password not strong enough"),
                )
                return@post
            }

            if (signupPassword != confirmPassword) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Passwords do not match"),
                )
                return@post
            }

            if (!emailValidation(signupEmail)) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Invalid email"),
                )
            }

            if (!phoneNumberValidation(phone_number)) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Invalid phone number"),
                )
            }

            if (UserQueries.userExists(signupUsername, signupEmail)) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Username or email already exists"),
                )
                return@post
            }

            val userId = UserQueries.createUser(signupUsername, signupPassword, signupEmail, forename, surname, address, phone_number, "customer")

            call.sessions.set(UserSession(userId, signupUsername, "customer"))
            val cartSession = call.sessions.get<CartSession>()
            if (cartSession != null) {
                CartQueries.mergeGuestCartToUser(cartSession.cart_id, userId)
            }
            call.respondRedirect("/")
        }

        get("/ResetPassword") {
            val link_token = call.request.queryParameters["token"] ?: ""

            val database_token = PasswordTokensQueries.getResetToken(link_token)
            if (database_token != null) {
                // Take them, to another webpage which will allow them to change their pasword, then delete the token afterwards.
                call.respondPebble(
                    "ResetPassword.peb",
                    mapOf(
                        "title" to "ResetPassword",
                        "token" to link_token,
                    ),
                )
            } else {
                call.respondPebble(
                    "ResetPassword.peb",
                    mapOf(
                        "title" to "ResetPassword",
                        "message" to "The password reset link was invalid, start another request.",
                    ),
                )
            }
        }

        post("/ResetPassword") {
            val params = call.receiveParameters()

            val new_password = params["new_password"] ?: ""
            val confirm_password = params["confirm_password"] ?: ""
            val link_token = params["token"] ?: ""

            val user_id = PasswordTokensQueries.getUserIdFromToken(link_token)

            if (user_id == null) {
                call.respondPebble(
                    "ResetPassword.peb",
                    mapOf(
                        "message" to "Invalid or expired token.",
                        "token" to link_token,
                    ),
                )
                return@post
            }

            if (!passwordValidation(new_password)) {
                call.respondPebble(
                    "ResetPassword.peb",
                    mapOf(
                        "title" to "ResetPassword",
                        "message" to "Password not strong enough",
                        "token" to link_token,
                    ),
                )
                return@post
            }

            if (new_password != confirm_password) {
                call.respondPebble(
                    "ResetPassword.peb",
                    mapOf(
                        "title" to "ResetPassword",
                        "message" to "Passwords do not match",
                        "token" to link_token,
                    ),
                )
                return@post
            } else {
                UserQueries.updateUserPassword(user_id, new_password)
                PasswordTokensQueries.deleteResetToken(link_token)
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "password_change" to "Password has been changed!",
                    ),
                )
            }
        }

        get("/ForgotPassword") {
            call.respondPebble(
                "ForgotPassword.peb",
                mapOf(
                    "title" to "ForgotPassword",
                ),
            )
        }

        post("/ForgotPassword") {
            val typed_email_address = call.receiveParameters()["email"] ?: ""

            if (emailValidation(typed_email_address)) {
                val user = UserQueries.getUserEmail(typed_email_address)

                // If a user does exist with this email, send password reset link.
                if (user != null) {
                    // Generate token and store token
                    val token = UUID.randomUUID().toString()
                    PasswordTokensQueries.createResetToken(user.user_id, token)

                    val codespaceName = System.getenv("CODESPACE_NAME")
                    val reset_link = "https://$codespaceName-8080.app.github.dev/ResetPassword?token=$token"

                    // Send reset password link to email via protocol (SMTP)
                    EmailService.sendEmail(typed_email_address, reset_link)
                }
            }

            // Even if the email matches to nothing, send the same response so attackers can't narrow down existing emails.
            call.respondPebble(
                "ForgotPassword.peb",
                mapOf(
                    "message" to "If this emails exists, a link has been sent to reset the password. Don't forget to check Spam!",
                ),
            )
        }

        // Marketing section, only accessible by people with the role - marketing
        get("/Marketing") {
            val session = call.sessions.get<UserSession>()

            // If user hasn't logged in, or does not have the role of marketing.
            if (session == null || session.role != "marketing") {
                call.respondRedirect("/Login")
                return@get
            }

            val sort = call.request.queryParameters["sort"] ?: "sales"
            val products = SalesFunctions.getFilterSalesData(sort)

            if (products.isEmpty()) {
                call.respondPebble(
                    "Marketing.peb",
                    mapOf(
                        "title" to "Marketing",
                        "warning" to "No sales made yet",
                    ),
                )
            } else {
                val total_sales = products.sumOf { it.total_sold }
                val total_revenue = (products.sumOf { it.total_revenue } * 100).toInt() / 100.0

                val category_totals = SalesFunctions.getCategorySales(products, sort)

                val categoryBarBytes = SalesFunctions.generateCategoryBarChart(category_totals, sort, Color(0xF2F0E3))
                val categoryChartBase64 = Base64.getEncoder().encodeToString(categoryBarBytes)

                val ranked_products = SalesFunctions.getTrendingSales(products)

                call.respondPebble(
                    "Marketing.peb",
                    mapOf(
                        "title" to "Marketing",
                        "products" to products,
                        "sort" to sort,
                        "total_sales" to total_sales,
                        "total_revenue" to total_revenue,
                        "category_totals" to category_totals,
                        "ranked_products" to ranked_products,
                        "categoryChartBase64" to categoryChartBase64,
                    ),
                )
            }
        }

        get("/ExportPdf") {
            val session = call.sessions.get<UserSession>()
            if (session == null || session.role != "marketing") {
                call.respondRedirect("/Login")
                return@get
            }

            val sort = call.request.queryParameters["sort"] ?: "sales"
            val products = SalesFunctions.getFilterSalesData(sort)

            if (products.isEmpty()) {
                call.respondPebble(
                    "Marketing.peb",
                    mapOf(
                        "title" to "Marketing",
                        "warning" to "No sales made yet",
                    ),
                )
            } else {
                val total_sales = products.sumOf { it.total_sold }
                val total_revenue = products.sumOf { it.total_revenue }

                val category_totals = SalesFunctions.getCategorySales(products, sort)

                val ranked_products = SalesFunctions.getTrendingSales(products)

                val categoryBarBytes = SalesFunctions.generateCategoryBarChart(category_totals, sort)
                // PDF generation
                val PDF = SalesFunctions.generatePDF(total_sales, total_revenue, category_totals, products, ranked_products, categoryBarBytes, sort)

                call.response.header(
                    io.ktor.http.HttpHeaders.ContentDisposition,
                    io.ktor.http.ContentDisposition.Attachment
                        .withParameter(io.ktor.http.ContentDisposition.Parameters.FileName, "marketing_by_$sort.pdf")
                        .toString(),
                )

                call.respondBytes(PDF, io.ktor.http.ContentType.Application.Pdf)
            }
        }

        // Warehouse section, only accessible by people with the role - warehouse
        get("/Warehouse") {
            val session = call.sessions.get<UserSession>()

            // If user hasn't logged in, or does not have the role of warehouse.
            if (session == null || ((session.role != "warehouse") && (session.role != "manager"))) {
                call.respondRedirect("/Login")
                return@get
            }

            val orders = OrderQueries.getOrdersByStatus(database.OrderStatus.ORDERED)
            if (orders.isEmpty()) {
                call.respondPebble("Warehouse.peb", mapOf("title" to "Warehouse", "warning" to "No Orders have been made"))
            } else {
                call.respondPebble("Warehouse.peb", mapOf("title" to "Warehouse", "orders" to orders))
            }
        }

        // Individual order from the warehouse page
        get("/WarehouseOrder") {
            val order_id = call.request.queryParameters["order_id"] ?: ""
            val orderDataList = OrderQueries.getOrdersForWarehouse(order_id.toInt())

            if (!orderDataList.isEmpty()) {
                val orderData = orderDataList[0]
                call.respondPebble("WarehouseOrder.peb", mapOf("title" to "WarehouseOrder", "orderData" to orderData))
            } else {
                call.respondPebble("WarehouseOrder.peb", mapOf("title" to "WarehouseOrder"))
            }
        }

        get("/Inventory") {
            val stock = StockQueries.getAllStock()
            call.respondPebble("Inventory.peb", mapOf("title" to "Inventory", "stock" to stock))
        }

        post("/AddStock") {
            val params = call.receiveParameters()
            val product_id = params["product_id"] ?: ""
            val shelf = params["shelf"] ?: ""
            var stock = StockQueries.getAllStock()

            if (product_id.toIntOrNull() == null) {
                call.respondPebble(
                    "Inventory.peb",
                    mapOf("title" to "Inventory", "error" to "Product ID is an integer", "stock" to stock),
                )
            }

            val exists = ProductQueries.productExists(product_id.toInt())
            if (exists) {
                val stock_id = StockQueries.createStock(product_id.toInt(), shelf)
                stock = StockQueries.getAllStock()

                call.respondPebble(
                    "Inventory.peb",
                    mapOf("title" to "Inventory", "confirmation_id" to product_id, "stock" to stock),
                )
            } else {
                val max_id = ProductQueries.totalProducts()
                call.respondPebble(
                    "Inventory.peb",
                    mapOf("title" to "Inventory", "error" to "Product ID does not exist. IDs are currently between 1 and $max_id", "stock" to stock),
                )
            }
        }

        // Page for creating warehouse account
        get("/WarehouseAccountCreate") {
            call.respondPebble("WarehouseAccountCreate.peb", mapOf("title" to "WarehouseAccountCreate"))
        }

        // Warehouse account creation
        post("/warehouseAccountCreate") {
            val params = call.receiveParameters()
            val signupUsername = params["signup_username"] ?: ""
            val signupPassword = params["signup_password"] ?: ""
            val confirmPassword = params["confirm_password"] ?: ""
            val signupEmail = params["signup_email"] ?: ""
            val forename = params["forename"] ?: ""
            val surname = params["surname"] ?: ""
            val address = params["address"] ?: ""
            val phone_number = params["phone_number"] ?: ""

            if (!passwordValidation(signupPassword)) {
                call.respondPebble(
                    "WarehouseAccountCreate.peb",
                    mapOf("title" to "WarehouseAccountCreate", "error" to "Password not strong enough"),
                )
                return@post
            }

            if (signupPassword != confirmPassword) {
                call.respondPebble(
                    "WarehouseAccountCreate.peb",
                    mapOf("title" to "WarehouseAccountCreate", "error" to "Passwords do not match"),
                )
                return@post
            }

            if (!emailValidation(signupEmail)) {
                call.respondPebble(
                    "WarehouseAccountCreate.peb",
                    mapOf("title" to "WarehouseAccountCreate", "error" to "Invalid email"),
                )
            }

            if (!phoneNumberValidation(phone_number)) {
                call.respondPebble(
                    "WarehouseAccountCreate.peb",
                    mapOf("title" to "Signup", "error" to "Invalid phone number"),
                )
            }

            if (UserQueries.userExists(signupUsername, signupEmail)) {
                call.respondPebble(
                    "WarehouseAccountCreate.peb",
                    mapOf("title" to "WarehouseAccountCreate", "error" to "Username or email already exists"),
                )
                return@post
            }

            val userId = UserQueries.createUser(signupUsername, signupPassword, signupEmail, forename, surname, address, phone_number, "warehouse")

            call.respondPebble(
                "WarehouseAccountCreate.peb",
                mapOf("title" to "WarehouseAccountCreate", "confirmation" to "Staff account created for", "forename" to forename, "surname" to surname),
            )
            return@post
        }

        post("/SubmitPicking") {
            val params = call.receiveParameters()
            val productPickedShelf: List<String> = params.getAll("shelf[]") ?: emptyList()
            val partials = (params.getAll("notAvailable[]") ?: emptyList()).toMutableList()
            val cancel: String? = params["cancel_id"]

            if ((productPickedShelf.isEmpty()) && (cancel != null)) {
                OrderQueries.UpdateStatus(cancel.toInt(), database.OrderStatus.CANCELLED)
                val paymentIntent_id = OrderQueries.getPaymentIntentId(cancel.toInt())
                if (paymentIntent_id != null) {
                    StripePayments.makeRefund(paymentIntent_id)
                }
                return@post call.respondRedirect("/Warehouse")
            } else {
                val (orderIdString, _, _) = productPickedShelf.first().split(",")
                val order_id = orderIdString.toInt()

                for (row in productPickedShelf) {
                    val (_, product_id, shelf) = row.split(",")
                    val stock_id = StockQueries.getStockId(product_id.toInt(), shelf)

                    if (stock_id != null) {
                        StockQueries.deleteStock(stock_id)
                    }
                }

                val order = OrderQueries.getOrdersForWarehouse(order_id)[0]
                val order_products = order.products

                // Count how many shelves were picked per product
                val pickedCounts = productPickedShelf
                    .map { it.split(",")[1].toInt() }
                    .groupingBy { it }
                    .eachCount()

                // Calculate missing selections
                for (product in order_products) {
                    val missing_amount = product.quantity - (pickedCounts[product.product_id] ?: 0)
                    if (missing_amount > 0) {
                        for (i in 1..missing_amount) {
                            partials.add(product.product_id.toString())
                        }
                    }
                }

                if (partials.isEmpty()) {
                    OrderQueries.UpdateStatus(order_id, database.OrderStatus.SHIPPING)
                } else {
                    OrderQueries.UpdateStatus(order_id, database.OrderStatus.PARTIAL)

                    var refundAmount: Double = 0.0

                    for (product_id in partials) {
                        val product = ProductQueries.getProduct(product_id.toInt())
                        if (product != null) {
                            refundAmount += product.price
                        }
                    }
                    // logic to refund
                    val paymentIntent_id = OrderQueries.getPaymentIntentId(order_id)
                    val refundInPence = refundAmount * 100
                    if (paymentIntent_id != null) {
                        StripePayments.makeRefund(paymentIntent_id, refundInPence.toLong())
                    }
                }

                call.respondRedirect("/Warehouse")
            }
        }

        get("/MarketingAccountCreate") {
            call.respondPebble("MarketingAccountCreate.peb", mapOf("title" to "MarketingAccountCreate"))
        }

        // Warehouse account creation
        post("/MarketingAccountCreate") {
            val params = call.receiveParameters()
            val signupUsername = params["signup_username"] ?: ""
            val signupPassword = params["signup_password"] ?: ""
            val confirmPassword = params["confirm_password"] ?: ""
            val signupEmail = params["signup_email"] ?: ""
            val forename = params["forename"] ?: ""
            val surname = params["surname"] ?: ""
            val address = params["address"] ?: ""
            val phone_number = params["phone_number"] ?: ""

            if (!passwordValidation(signupPassword)) {
                call.respondPebble(
                    "MarketingAccountCreate.peb",
                    mapOf("title" to "MarketingAccountCreate", "error" to "Password not strong enough"),
                )
                return@post
            }

            if (signupPassword != confirmPassword) {
                call.respondPebble(
                    "MarketingAccountCreate.peb",
                    mapOf("title" to "MarketingAccountCreate", "error" to "Passwords do not match"),
                )
                return@post
            }

            if (!emailValidation(signupEmail)) {
                call.respondPebble(
                    "MarketingAccountCreate.peb",
                    mapOf("title" to "MarketingAccountCreate", "error" to "Invalid email"),
                )
            }

            if (!phoneNumberValidation(phone_number)) {
                call.respondPebble(
                    "MarketingAccountCreate.peb",
                    mapOf("title" to "Signup", "error" to "Invalid phone number"),
                )
            }

            if (UserQueries.userExists(signupUsername, signupEmail)) {
                call.respondPebble(
                    "MarketingAccountCreate.peb",
                    mapOf("title" to "MarketingAccountCreate", "error" to "Username or email already exists"),
                )
                return@post
            }

            val userId = UserQueries.createUser(signupUsername, signupPassword, signupEmail, forename, surname, address, phone_number, "marketing")

            call.respondPebble(
                "MarketingAccountCreate.peb",
                mapOf("title" to "MarketingAccountCreate", "confirmation" to "Staff account created for", "forename" to forename, "surname" to surname),
            )
            return@post
        }

        get("/Comments") {
            val comments = CommentsQueries.getComments()
            call.respondPebble("Comments.peb", mapOf("title" to "Comments", "comments" to comments))
        }

        post("/Delete_Comment") {
            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondRedirect("/login")
                return@post
            }

            val comment_id = call.receiveParameters()["comment_id"] ?: ""
            CommentsQueries.deleteComment(comment_id.toInt())
            call.respondRedirect("/Comments")
        }

        post("/Submit_Comment") {
            val session = call.sessions.get<UserSession>()
            if (session == null) {
                call.respondRedirect("/login")
                return@post
            }

            val comment = call.receiveParameters()["comment"] ?: ""
            CommentsQueries.createComment(session.user_id, comment)
            call.respondRedirect("/Comments")
        }
    }
}
