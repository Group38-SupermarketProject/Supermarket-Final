package org.example
import com.lowagie.text.Document
import com.lowagie.text.Element
import com.lowagie.text.Font
import com.lowagie.text.Paragraph
import com.lowagie.text.Phrase
import com.lowagie.text.pdf.PdfPTable
import com.lowagie.text.pdf.PdfWriter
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

fun Application.configureRouting() {
    routing {
        staticResources("/static", "static")

        get("/") {
            GenerateDatabase.generateDB()
            val search = call.request.queryParameters["q"] ?: ""
            val results = ProductQueries.searchProducts(search) // Provides search results

            val products = ProductQueries.getAllProducts() // Provides defualt list for users when not searching

            call.respondPebble(
                "index.peb",
                mapOf(
                    "title" to "Home",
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
                val customer_details = UserQueries.getUserDetails(session.user_id)[0]
                val orders = OrderQueries.getOrdersForUser(session.user_id)
                call.respondPebble(
                    "Account.peb",
                    mapOf(
                        "customer_details" to customer_details,
                        "orders" to orders,
                        "title" to "Account",
                    ),
                )
            }
        }

        // Cart page – displays the current logged-in user's shopping cart
        get("/Cart") {
            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to view cart",
                    ),
                )
                return@get
            }

            val cartItems = CartQueries.getCartItems(session.user_id)
            val total = CartQueries.getCartTotal(session.user_id)

            call.respondPebble(
                "Cart.peb",
                mapOf(
                    "title" to "Cart",
                    "cartItems" to cartItems.map { item ->
                        mapOf(
                            "cart_item_id" to item.cart_item_id,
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
            val session = call.sessions.get<UserSession>()

            if (session == null) {
                call.respondPebble(
                    "Login.peb",
                    mapOf(
                        "title" to "Login",
                        "error" to "Need to login to use cart",
                    ),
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
                        "error" to "Need to login to use cart",
                    ),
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
                        "error" to "Need to login to use cart",
                    ),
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
                        "error" to "Need to login to use cart",
                    ),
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

            val cartItems = CartQueries.getCartItems(session.user_id)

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

            val products = CartQueries.getCartItems(session.user_id)

            for (product in products) {
                for (i in 1..product.quantity) {
                    OrderQueries.addProductOrder(order_id, product.product_id)
                }
                CartQueries.removeCartItem(product.cart_item_id)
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
                    call.sessions.set(
                        UserSession(
                            user[Users.user_id],
                            username.lowercase(),
                            user[Users.role],
                        ),
                    )
                    if (user[Users.role] == "customer") {
                        call.respondRedirect("/")
                    } else if (user[Users.role] == "warehouse") {
                        call.respondRedirect("/Warehouse")
                    } else if (user[Users.role] == "marketing") {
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

            val userId = UserQueries.createUser(signupUsername, signupPassword, signupEmail, forename, surname, address, phone_number, "customer")

            call.sessions.set(UserSession(userId, signupUsername, "customer"))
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

            val sort = call.request.queryParameters["sort"] ?: "sold"
            val products = OrderQueries.getSalesData().let {
                when (sort) {
                    "sold" -> it.sortedByDescending { it.total_sold }
                    "revenue" -> it.sortedByDescending { it.total_revenue }
                    else -> it
                }
            }

            val total_sales = products.sumOf { it.total_sold }
            val total_revenue = products.sumOf { it.total_revenue }

            val category_totals = products
                .groupBy { it.category }
                .mapValues { (_, list) ->
                    mapOf(
                        "sales" to list.sumOf { it.total_sold },
                        "revenue" to list.sumOf { it.total_revenue },
                    )
                }

            val N = 2
            val last_N_sales = OrderQueries.getSalesData(N)

            val scored_products = mutableListOf<Pair<database.ProductSalesData, Double>>()
            for (recent in last_N_sales) {
                for (product in products) {
                    if (recent.product_id == product.product_id) {
                        val score = recent.percentage_sales / product.percentage_sales
                        scored_products.add(recent to score)
                    }
                }
            }

            val ranked_products = scored_products
                .filter { it.second > 1.0 }
                .sortedByDescending { it.second }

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
                ),
            )
        }

        get("/Marketing/ExportPdf") {
    val session = call.sessions.get<UserSession>()
    if (session == null || session.role != "marketing") {
        call.respondRedirect("/Login")
        return@get
    }

    // Reuse the same data for the dashboard
    val sort = call.request.queryParameters["sort"] ?: "sold"
    val products = OrderQueries.getSalesData().let {
        when (sort) {
            "sold" -> it.sortedByDescending { it.total_sold }
            "revenue" -> it.sortedByDescending { it.total_revenue }
            else -> it
        }
    }

    val totalSales = products.sumOf { it.total_sold }
    val totalRevenue = products.sumOf { it.total_revenue }

    val categoryTotals = products
        .groupBy { it.category }
        .mapValues { (_, list) ->
            mapOf(
                "sales" to list.sumOf { it.total_sold },
                "revenue" to list.sumOf { it.total_revenue },
            )
        }

        val N = 2
        val last_N_sales = OrderQueries.getSalesData(N)

    val scored_products = mutableListOf<Pair<database.ProductSalesData, Double>>()
            for (recent in last_N_sales) {
                for (product in products) {
                    if (recent.product_id == product.product_id) {
                        val score = recent.percentage_sales / product.percentage_sales
                        scored_products.add(recent to score)
                    }
                }
            }

            val ranked_products = scored_products
                .filter { it.second > 1.0 }
                .sortedByDescending { it.second }

    // PDF generation
    val titleFont = Font(Font.HELVETICA, 20f, Font.BOLD)
    val subtitleFont = Font(Font.HELVETICA, 14f, Font.BOLD)
    val headerFont = Font(Font.HELVETICA, 12f, Font.BOLD)

    val output = java.io.ByteArrayOutputStream()
    val document = com.lowagie.text.Document()
    com.lowagie.text.pdf.PdfWriter.getInstance(document, output)

    document.open()

    document.add(com.lowagie.text.Paragraph("Marketing Report", titleFont))
    document.add(com.lowagie.text.Paragraph(" "))

    document.add(com.lowagie.text.Paragraph("Total units sold: $totalSales"))
    document.add(com.lowagie.text.Paragraph("Total revenue: £$totalRevenue"))
    document.add(com.lowagie.text.Paragraph(" "))

    document.add(com.lowagie.text.Paragraph("Sales by category", subtitleFont))
    document.add(com.lowagie.text.Paragraph(" "))

    val categoriesTable = PdfPTable(3)
categoriesTable.widthPercentage = 100f

categoriesTable.addCell(Phrase("Category", headerFont))
categoriesTable.addCell(Phrase("Sales", headerFont))
categoriesTable.addCell(Phrase("Revenue", headerFont))

for ((category, totals) in categoryTotals) {
    categoriesTable.addCell(category)
    categoriesTable.addCell(totals["sales"].toString())
    categoriesTable.addCell("£${totals["revenue"]}")
}

document.add(categoriesTable)

    document.add(com.lowagie.text.Paragraph(" "))
    document.add(com.lowagie.text.Paragraph("Products with all time top sales:", subtitleFont))
    document.add(com.lowagie.text.Paragraph(" "))

    val topTable = PdfPTable(4)
topTable.widthPercentage = 100f

topTable.addCell(Phrase("product ID", headerFont))
topTable.addCell(Phrase("product name", headerFont))
topTable.addCell(Phrase("Sales", headerFont))
topTable.addCell(Phrase("Revenue", headerFont))

for (product in products) {
    topTable.addCell("${product.product_id}")
    topTable.addCell("${product.product_name}")
    topTable.addCell("${product.total_sold}")
    topTable.addCell("£${product.total_revenue}")
}

document.add(topTable)

    document.add(com.lowagie.text.Paragraph(" "))
    document.add(com.lowagie.text.Paragraph("Currently trending products", subtitleFont))
    document.add(com.lowagie.text.Paragraph(" "))

    val trendingTable = PdfPTable(3)
trendingTable.widthPercentage = 100f

trendingTable.addCell(Phrase("product ID", headerFont))
trendingTable.addCell(Phrase("product name", headerFont))
trendingTable.addCell(Phrase("Sales ratio", headerFont))


for (product in ranked_products) {
    trendingTable.addCell("${product.first.product_id}")
    trendingTable.addCell("${product.first.product_name}")
    trendingTable.addCell("${product.second}")
}

document.add(trendingTable)

    document.close()

    call.response.header(
        io.ktor.http.HttpHeaders.ContentDisposition,
        io.ktor.http.ContentDisposition.Attachment
            .withParameter(io.ktor.http.ContentDisposition.Parameters.FileName, "marketing.pdf")
            .toString()
    )

    call.respondBytes(output.toByteArray(), io.ktor.http.ContentType.Application.Pdf)
}

        // Warehouse section, only accessible by people with the role - warehouse
        get("/Warehouse") {
            val session = call.sessions.get<UserSession>()

            // If user hasn't logged in, or does not have the role of warehouse.
            if (session == null || session.role != "warehouse") {
                call.respondRedirect("/Login")
                return@get
            }

            val orders = OrderQueries.getOrdersByStatus(database.OrderStatus.ORDERED)
            call.respondPebble("Warehouse.peb", mapOf("title" to "Warehouse", "orders" to orders))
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

        get("/Delivery") {
            call.respondPebble("Delivery.peb", mapOf("title" to "Delivery"))
        }

        post("/AddStock") {
            val params = call.receiveParameters()
            val product_id = params["product"] ?: ""
            val shelf = params["shelf"] ?: ""

            val exists = ProductQueries.productExists(product_id.toInt())
            if (exists) {
                val stock_id = StockQueries.createStock(product_id.toInt(), shelf)

                call.respondPebble(
                    "Delivery.peb",
                    mapOf("title" to "Delivery", "confirmation_id" to product_id),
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
            val phone_number = params["phone_number"] ?: ""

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
            val partials: List<String> = params.getAll("notAvailable[]") ?: emptyList()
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
        post("/marketingAccountCreate") {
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

            val userId = UserQueries.createUser(signupUsername, signupPassword, signupEmail, forename, surname, address, phone_number, "marketing")

            call.respondPebble(
                "MarketingAccountCreate.peb",
                mapOf("title" to "MarketingAccountCreate", "confirmation" to "Staff account created for", "forename" to forename, "surname" to surname),
            )
            return@post
        }
    }
}
