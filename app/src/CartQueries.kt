package org.example

import database.CartItems
import database.Products
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

object CartQueries {

    fun addToCart(customerId: Int, productId: Int) {
        transaction {
            val existingItem = CartItems.selectAll()
                .where {
                    (CartItems.customer_id eq customerId) and (CartItems.product_id eq productId)
                }
                .singleOrNull()

            if (existingItem == null) {
                CartItems.insert {
                    it[customer_id] = customerId
                    it[product_id] = productId
                    it[quantity] = 1
                }
            } else {
                val cartItemId = existingItem[CartItems.cart_item_id]
                val currentQuantity = existingItem[CartItems.quantity]

                CartItems.update({ CartItems.cart_item_id eq cartItemId }) {
                    it[CartItems.quantity] = currentQuantity + 1
                }
            }
        }
    }

    fun getCartItems(customerId: Int): List<CartItemData> {
        return transaction {
            CartItems.join(
                Products,
                JoinType.INNER,
                additionalConstraint = { CartItems.product_id eq Products.product_id },
            )
                .selectAll()
                .where { CartItems.customer_id eq customerId }
                .map {
                    val price = it[Products.price]
                    val quantity = it[CartItems.quantity]

                    CartItemData(
                        cart_item_id = it[CartItems.cart_item_id],
                        customer_id = it[CartItems.customer_id],
                        product_id = it[Products.product_id],
                        product_name = it[Products.product_name],
                        price = price,
                        quantity = quantity,
                        subtotal = price * quantity,
                    )
                }
        }
    }

    fun removeCartItem(cartItemId: Int) {
        transaction {
            CartItems.deleteWhere { CartItems.cart_item_id eq cartItemId }
        }
    }

    fun increaseQuantity(cartItemId: Int) {
        transaction {
            val item = CartItems.selectAll()
                .where { CartItems.cart_item_id eq cartItemId }
                .single()

            val quantity = item[CartItems.quantity]

            CartItems.update({ CartItems.cart_item_id eq cartItemId }) {
                it[CartItems.quantity] = quantity + 1
            }
        }
    }

    fun decreaseQuantity(cartItemId: Int) {
        transaction {
            val item = CartItems.selectAll()
                .where { CartItems.cart_item_id eq cartItemId }
                .single()

            val quantity = item[CartItems.quantity]

            if (quantity > 1) {
                CartItems.update({ CartItems.cart_item_id eq cartItemId }) {
                    it[CartItems.quantity] = quantity - 1
                }
            } else {
                CartItems.deleteWhere { CartItems.cart_item_id eq cartItemId }
            }
        }
    }

    fun getCartTotal(customerId: Int): Double {
        return getCartItems(customerId).sumOf { it.subtotal }
    }

    // Delete every item in cart belonging to that user
    fun clearCart(customerId: Int) {
        transaction {
            CartItems.deleteWhere { CartItems.customer_id eq customer Id }
        }
    }
}
