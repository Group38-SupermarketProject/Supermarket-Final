package org.example

import kotlin.random.Random

/**
 * Populates the database with initial data when running the application
 * for the first time or when the product table is empty.
 *
 * - Checks whether any products exist in the database.
 * - If the database is empty, it is implied the database needs filling,
 * it inserts a full set of test values into the database
 *
 * This function is intended for development and testing environments to ensure
 * the application starts with meaningful sample data.
 *
 * The test orders added will have their payments confirmed manually
 * This will make examples for the project demo and marking, it is not intended to be used this way every time
 */
object GenerateDatabase {
    suspend fun generateDB() {
        val products = ProductQueries.getAllProducts()
        if (products.isEmpty()) {
            ApiFunction.ApiToDatabase()
            UserQueries.createUser("test", "test123", "test@email.com", "test", "customer", "tester", "07566", "customer")
            UserQueries.createUser("warehouse", "warehouse123", "warehouse@email.com", "ware", "house", "house of ware", "07577", "warehouse")
            UserQueries.createUser("marketing", "marketing123", "marketing@email.com", "market", "ing", "inn of the market", "07588", "marketing")
            UserQueries.createUser("manager", "manager123", "manager@email.com", "manager", "of nothing", "manageering road", "07599", "manager")
            repeat(10) {
                val maxOrderAmountInPence = 1250000L
                val paymentIntent = StripePayments.createPaymentIntent(maxOrderAmountInPence) // These create fake payments that I can confirm in the strip dashboard
                val confirmedIntent = paymentIntent.confirm(
                    mapOf(
                        "payment_method" to "pm_card_visa",
                        "return_url" to "https://mosaico.com/stripe-return",
                    ),
                )
                val orderId = OrderQueries.createNewOrder(1, confirmedIntent.id)
                repeat(5) {
                    val productId = Random.nextInt(1, 31) // 1–30 product ID
                    OrderQueries.addProductOrder(orderId, productId)
                }
            }
            val shelves = listOf("1A", "1B", "2A", "3A", "4A", "4B", "4C")
            repeat(70) {
                val productId = Random.nextInt(1, 31) // 1–30 product ID
                val randomShelf = shelves[Random.nextInt(0, 7) ]
                StockQueries.createStock(productId, randomShelf)
            }
        }
    }
}
