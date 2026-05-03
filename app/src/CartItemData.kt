package org.example

data class CartItemData(
    val cart_item_id: Int?,
    val customer_id: Int?,
    val product_id: Int,
    val product_name: String,
    val price: Double,
    val quantity: Int,
    val subtotal: Double,
    val image_path: String?,
    val description: String,
)
