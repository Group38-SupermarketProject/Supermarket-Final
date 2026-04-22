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
import java.util.Base64
import java.util.UUID

fun Application.configureRouting() {
    routing {
        staticResources("/static", "static")

        get("/") {
            GenerateDatabase.generateDB()
            val search = call.request.queryParameters["q"] ?: ""
            val results = ProductQueries.searchProducts(search) // Provides search results

            val orderedProducts = SalesFunctions.getFilterSalesData("sales")
            val trending = SalesFunctions.getTrendingSales(orderedProducts).take(4)
            val trendingProducts =
                trending.map { (sales_data, score) ->
                    ProductQueries.getProduct(sales_data.product_id)
                }

            val products = ProductQueries.getAllProducts() // Provides defualt list for users when not searching
            call.respondPebble(
                "index.peb",
                mapOf(
                    "title" to "Home",
                    "trending_products" to trendingProducts,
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
                val customerDetails = UserQueries.getUserDetails(session.user_id)[0]
                val orders = OrderQueries.getOrdersForUser(session.user_id)
                call.respondPebble(
                    "Account.peb",
                    mapOf(
                        "customer_details" to customerDetails,
                        "orders" to orders,
                        "title" to "Account",
                    ),
                )
            }
        }

        // Cart page – displays the current logged-in user's shopping cart
        get("/Cart") {
            val userSession = call.sessions.get<UserSession>()
            var cartSession = call.sessions.get<CartSession>()

            if (cartSession == null) {
                cartSession = CartSession(UUID.randomUUID().toString())
                call.sessions.set(cartSession)
            }

            val cartItems =
                CartQueries.getCartItems(
                    userSession?.user_id,
                    cartSession.cart_id,
                )
            val total =
                CartQueries.getCartTotal(
                    userSession?.user_id,
                    cartSession.cart_id,
                )

            val cartProductIds = cartItems.map { it.product_id }

            if (cartProductIds.isEmpty()) {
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

            val orderIds = OrderQueries.getOrderContaining(cartProductIds)
            val productIds = OrderQueries.getProductsForOrders(orderIds)

            val commonProducts =
                productIds
                    .filter { it !in cartProductIds }
                    .groupingBy { it }
                    .eachCount()

            val recommendedId = commonProducts.maxByOrNull { it.value }

            if (recommendedId != null) {
                val recommendation = ProductQueries.getProduct(recommendedId.key)
                if (recommendation != null) {
                    call.respondPebble(
                        "Cart.peb",
                        mapOf(
                            "title" to "Cart",
                            "cartItems" to
                                cartItems.map { item ->
                                    mapOf(
                                        "cart_item_id" to (item.cart_item_id ?: 0),
                                        "product_name" to item.product_name,
                                        "price" to String.format("%.2f", item.price),
                                        "quantity" to item.quantity,
                                        "subtotal" to String.format("%.2f", item.subtotal),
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
                    "cartItems" to
                        cartItems.map { item ->
                            mapOf(
                                "cart_item_id" to (item.cart_item_id ?: 0),
                                "product_name" to item.product_name,
                                "price" to String.format("%.2f", item.price),
                                "quantity" to item.quantity,
                                "subtotal" to String.format("%.2f", item.subtotal),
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
                        "error" to "Need to login to checkout",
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
                    "publishableKey" to
                        "pk_test_51TMSaADbWEjONSdMtlJSzC3fsjQajPpTPOBFx5kMXxHxkyfxoVTvey4LM7U9xMWCEs1m4gQOTIpa0rfSI0VYY4LM00HXqqJI7P",
                ),
            )
        }

        post("/finalise-order") {
            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondText("Not logged in", status = HttpStatusCode.Unauthorized)
                return@post
            }

            val paymentIntentId = call.receiveText().trim()

            if (paymentIntentId.isBlank()) {
                call.respondText("Missing payment Intent Id", status = HttpStatusCode.BadRequest)
                return@post
            }

            val paymentIntent = StripePayments.getPaymentIntent(paymentIntentId)

            if (paymentIntent.status != "succeeded") {
                call.respondText("Payment not completed", status = HttpStatusCode.BadRequest)
                return@post
            }

            val orderId = OrderQueries.createNewOrder(session.user_id, paymentIntentId)

            val products = CartQueries.getCartItems(session.user_id, "logged-in-user")

            for (product in products) {
                for (i in 1..product.quantity) {
                    OrderQueries.addProductOrder(orderId, product.product_id)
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
                        call.respondRedirect("/")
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
            val phoneNumber = params["phone_number"] ?: ""

            if (signupPassword != confirmPassword) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Passwords do not match"),
                )
                return@post
            }

            if (UserQueries.userExists(signupUsername, signupEmail)) {
                call.respondPebble(
                    "SignUp.peb",
                    mapOf("title" to "Signup", "error" to "Username or e-mail already exists"),
                )
                return@post
            }

            val userId =
                UserQueries.createUser(
                    signupUsername,
                    signupPassword,
                    signupEmail,
                    forename,
                    surname,
                    address,
                    phoneNumber,
                    "customer",
                )

            call.sessions.set(UserSession(userId, signupUsername, "customer"))
            val cartSession = call.sessions.get<CartSession>()
            if (cartSession != null) {
                CartQueries.mergeGuestCartToUser(cartSession.cart_id, userId)
            }
            call.respondRedirect("/")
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

            val totalSales = products.sumOf { it.total_sold }
            val totalRevenue = products.sumOf { it.total_revenue }

            val categoryTotals = SalesFunctions.getCategorySales(products, sort)

            val categoryBarBytes = SalesFunctions.generateCategoryBarChart(categoryTotals, sort)
            val categoryChartBase64 = Base64.getEncoder().encodeToString(categoryBarBytes)

            val rankedProducts = SalesFunctions.getTrendingSales(products)

            call.respondPebble(
                "Marketing.peb",
                mapOf(
                    "title" to "Marketing",
                    "products" to products,
                    "sort" to sort,
                    "total_sales" to totalSales,
                    "total_revenue" to totalRevenue,
                    "category_totals" to categoryTotals,
                    "ranked_products" to rankedProducts,
                    "categoryChartBase64" to categoryChartBase64,
                ),
            )
        }

        get("/ExportPdf") {
            val session = call.sessions.get<UserSession>()
            if (session == null || session.role != "marketing") {
                call.respondRedirect("/Login")
                return@get
            }

            val sort = call.request.queryParameters["sort"] ?: "sales"
            val products = SalesFunctions.getFilterSalesData(sort)

            val totalSales = products.sumOf { it.total_sold }
            val totalRevenue = products.sumOf { it.total_revenue }

            val categoryTotals = SalesFunctions.getCategorySales(products, sort)

            val rankedProducts = SalesFunctions.getTrendingSales(products)

            val categoryBarBytes = SalesFunctions.generateCategoryBarChart(categoryTotals, sort)
            // pdf generation
            val pdf =
                SalesFunctions.generatePDF(
                    totalSales,
                    totalRevenue,
                    categoryTotals,
                    products,
                    rankedProducts,
                    categoryBarBytes,
                    sort,
                )

            call.response.header(
                io.ktor.http.HttpHeaders.ContentDisposition,
                io.ktor.http.ContentDisposition.Attachment
                    .withParameter(io.ktor.http.ContentDisposition.Parameters.FileName, "marketing_by_$sort.pdf")
                    .toString(),
            )

            call.respondBytes(pdf, io.ktor.http.ContentType.Application.Pdf)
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
            call.respondPebble("Warehouse.peb", mapOf("title" to "Warehouse", "orders" to orders))
        }

        // Individual order from the warehouse page
        get("/WarehouseOrder") {
            val orderId = call.request.queryParameters["order_id"] ?: ""
            val orderDataList = OrderQueries.getOrdersForWarehouse(orderId.toInt())

            if (!orderDataList.isEmpty()) {
                val orderData = orderDataList[0]
                call.respondPebble("WarehouseOrder.peb", mapOf("title" to "WarehouseOrder", "orderData" to orderData))
            } else {
                call.respondPebble("WarehouseOrder.peb", mapOf("title" to "WarehouseOrder"))
            }
        }

        get("/Delivery") {
            call.respondPebble("Delivery.peb", mapOf("title" to "Delivery"))
        }

        post("/AddStock") {
            val params = call.receiveParameters()
            val productId = params["product"] ?: ""
            val shelf = params["shelf"] ?: ""

            val exists = ProductQueries.productExists(productId.toInt())
            if (exists) {
                val stockId = StockQueries.createStock(productId.toInt(), shelf)

                call.respondPebble(
                    "Delivery.peb",
                    mapOf("title" to "Delivery", "confirmation_id" to productId),
                )
            } else {
                call.respondPebble(
                    "Delivery.peb",
                    mapOf("title" to "Delivery", "error" to "Product ID does not exist"),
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
            val phoneNumber = params["phone_number"] ?: ""

            if (signupPassword != confirmPassword) {
                call.respondPebble(
                    "WarehouseAccountCreate.peb",
                    mapOf("title" to "WarehouseAccountCreate", "error" to "Passwords do not match"),
                )
                return@post
            }

            if (UserQueries.userExists(signupUsername, signupEmail)) {
                call.respondPebble(
                    "WarehouseAccountCreate.peb",
                    mapOf("title" to "WarehouseAccountCreate", "error" to "Username or e-mail already exists"),
                )
                return@post
            }

            val userId =
                UserQueries.createUser(
                    signupUsername,
                    signupPassword,
                    signupEmail,
                    forename,
                    surname,
                    address,
                    phoneNumber,
                    "warehouse",
                )

            call.respondPebble(
                "WarehouseAccountCreate.peb",
                mapOf(
                    "title" to "WarehouseAccountCreate",
                    "confirmation" to "Staff account created for",
                    "forename" to forename,
                    "surname" to surname,
                ),
            )
            return@post
        }

        post("/SubmitPicking") {
            val params = call.receiveParameters()
            val productPickedShelf: List<String> = params.getAll("shelf[]") ?: emptyList()
            val partials: List<String> = params.getAll("notAvailable[]") ?: emptyList()
            val cancel: String? = params["cancel_id"]

            if ((productPickedShelf.isEmpty()) && (cancel != null)) {
                OrderQueries.UpdateStatus(cancel.toInt(), database.OrderStatus.CANCELLED)
                val paymentIntentId = OrderQueries.getPaymentIntentId(cancel.toInt())
                if (paymentIntentId != null) {
                    StripePayments.makeRefund(paymentIntentId)
                }
                return@post call.respondRedirect("/Warehouse")
            } else {
                val (orderIdString, _, _) = productPickedShelf.first().split(",")
                val orderId = orderIdString.toInt()

                for (row in productPickedShelf) {
                    val (_, productId, shelf) = row.split(",")
                    val stockId = StockQueries.getStockId(productId.toInt(), shelf)

                    if (stockId != null) {
                        StockQueries.deleteStock(stockId)
                    }
                }

                if (partials.isEmpty()) {
                    OrderQueries.UpdateStatus(orderId, database.OrderStatus.SHIPPING)
                } else {
                    OrderQueries.UpdateStatus(orderId, database.OrderStatus.PARTIAL)

                    var refundAmount: Double = 0.0

                    for (productId in partials) {
                        val product = ProductQueries.getProduct(productId.toInt())
                        if (product != null) {
                            refundAmount += product.price
                        }
                    }
                    // logic to refund
                    val paymentIntentId = OrderQueries.getPaymentIntentId(orderId)
                    val refundInPence = refundAmount * 100
                    if (paymentIntentId != null) {
                        StripePayments.makeRefund(paymentIntentId, refundInPence.toLong())
                    }
                }

                call.respondRedirect("/Warehouse")
            }
        }

        get("/MarketingAccountCreate") {
            call.respondPebble("MarketingAccountCreate.peb", mapOf("title" to "MarketingAccountCreate"))
        }

        // Warehouse account creation
        post("/marketingAccountCreate") {
            val params = call.receiveParameters()
            val signupUsername = params["signup_username"] ?: ""
            val signupPassword = params["signup_password"] ?: ""
            val confirmPassword = params["confirm_password"] ?: ""
            val signupEmail = params["signup_email"] ?: ""
            val forename = params["forename"] ?: ""
            val surname = params["surname"] ?: ""
            val address = params["address"] ?: ""
            val phoneNumber = params["phone_number"] ?: ""

            if (signupPassword != confirmPassword) {
                call.respondPebble(
                    "MarketingAccountCreate.peb",
                    mapOf("title" to "MarketingAccountCreate", "error" to "Passwords do not match"),
                )
                return@post
            }

            if (UserQueries.userExists(signupUsername, signupEmail)) {
                call.respondPebble(
                    "MarketingAccountCreate.peb",
                    mapOf("title" to "MarketingAccountCreate", "error" to "Username or e-mail already exists"),
                )
                return@post
            }

            val userId =
                UserQueries.createUser(
                    signupUsername,
                    signupPassword,
                    signupEmail,
                    forename,
                    surname,
                    address,
                    phoneNumber,
                    "marketing",
                )

            call.respondPebble(
                "MarketingAccountCreate.peb",
                mapOf(
                    "title" to "MarketingAccountCreate",
                    "confirmation" to "Staff account created for",
                    "forename" to forename,
                    "surname" to surname,
                ),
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

            val commentId = call.receiveParameters()["comment_id"] ?: ""
            CommentsQueries.deleteComment(commentId.toInt())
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
