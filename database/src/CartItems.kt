package database

import org.jetbrains.exposed.v1.core.Table

/**
 * Stores items in a customer's account
 *
 * Each cart item links to either a guest account's session or a userID
 *
 * Each row respresents one product in a cart, quantity stacking
 */
object CartItems : Table("cart_items") {

    val cart_session_id = varchar("cart_session_id", 255).nullable()
    val cart_item_id = integer("cart_item_id").autoIncrement()
    val customer_id = integer("customer_id").nullable()
    val product_id = integer("product_id")
    val quantity = integer("quantity")

    override val primaryKey = PrimaryKey(cart_item_id)
}
