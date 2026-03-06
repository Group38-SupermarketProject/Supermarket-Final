package org.example

data class ProductData(
    val product_id: Int,
    val copy_id: Int,
    val product_name: String,
    val price: Double,
    val rating: Int,
    val category: String,
    val description: String,
    val dietary_info: String
)