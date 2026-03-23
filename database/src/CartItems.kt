package database

import org.jetbrains.exposed.v1.core.Table

object CartItems : Table("cart_items") {
    val cart_item_id = integer("cart_item_id").autoIncrement()
    val customer_id = integer("customer_id")
    val product_id = integer("product_id")
    val quantity = integer("quantity")
    override val primaryKey = PrimaryKey(cart_item_id)
}
