package org.example

import kotlin.random.Random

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
                OrderQueries.createNewOrder(1, "test")
            }
            repeat(100) {
                val orderId = Random.nextInt(1, 11)
                val productId = Random.nextInt(1, 31) // 1–30 product ID

                OrderQueries.addProductOrder(orderId, productId)
            }
        }
    }
}
