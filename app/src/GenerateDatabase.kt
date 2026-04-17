package org.example

object GenerateDatabase {
    suspend fun generateDB () {
        val products = ProductQueries.getAllProducts()
        if (products.isEmpty()){
            ApiFunction.ApiToDatabase()
            UserQueries.createUser("warehouse", "warehouse123", "warehouse@email.com", "ware", "house", "house of ware", "07577", "warehouse")
            UserQueries.createUser("marketing", "marketing123", "marketing@email.com", "market", "ing", "inn of the market", "07588", "marketing")
        }
    }
}
