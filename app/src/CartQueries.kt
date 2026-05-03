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

    fun addToCart(customerId: Int?, cartId: String, productId: Int) {
        transaction {
            val existingItem = CartItems.selectAll()
                .where {
                    if (customerId != null) {
                        (CartItems.customer_id eq customerId) and (CartItems.product_id eq productId)
                    } else {
                        (CartItems.cart_session_id eq cartId) and (CartItems.product_id eq productId)
                    }
                }
                .singleOrNull()

            if (existingItem == null) {
                CartItems.insert {
                    it[customer_id] = customerId
                    it[cart_session_id] = if (customerId == null) cartId else null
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

    fun getCartItems(customerId: Int?, cartId: String): List<CartItemData> {
        return transaction {
            CartItems.join(
                Products,
                JoinType.INNER,
                additionalConstraint = { CartItems.product_id eq Products.product_id },
            )
                .selectAll()
                .where {
                    if (customerId != null) {
                        CartItems.customer_id eq customerId
                    } else {
                        CartItems.cart_session_id eq cartId
                    }
                }
                .map {
                    val price = it[Products.price]
                    val quantity = it[CartItems.quantity]

                    CartItemData(
                        cart_item_id = it[CartItems.cart_item_id],
                        customer_id = it[CartItems.customer_id],
                        product_id = it[Products.product_id],
                        product_name = it[Products.product_name],
                        description = it[Products.description],
                        price = price,
                        quantity = quantity,
                        subtotal = price * quantity,
                        image_path = it[Products.image_path],
                        description = it[Products.description],
                    )
                }
        }
    }

    fun removeCartItem(customerId: Int?, cartId: String, cartItemId: Int) {
        transaction {
            CartItems.deleteWhere {
                if (customerId != null) {
                    (CartItems.cart_item_id eq cartItemId) and (CartItems.customer_id eq customerId)
                } else {
                    (CartItems.cart_item_id eq cartItemId) and (CartItems.cart_session_id eq cartId)
                }
            }
        }
    }

    fun increaseQuantity(customerId: Int?, cartId: String, cartItemId: Int) {
        transaction {
            val item = CartItems.selectAll()
                .where {
                    if (customerId != null) {
                        (CartItems.cart_item_id eq cartItemId) and (CartItems.customer_id eq customerId)
                    } else {
                        (CartItems.cart_item_id eq cartItemId) and (CartItems.cart_session_id eq cartId)
                    }
                }
                .singleOrNull() ?: return@transaction

            val quantity = item[CartItems.quantity]

            CartItems.update({ CartItems.cart_item_id eq cartItemId }) {
                it[CartItems.quantity] = quantity + 1
            }
        }
    }

    fun decreaseQuantity(customerId: Int?, cartId: String, cartItemId: Int) {
        transaction {
            val item = CartItems.selectAll()
                .where {
                    if (customerId != null) {
                        (CartItems.cart_item_id eq cartItemId) and (CartItems.customer_id eq customerId)
                    } else {
                        (CartItems.cart_item_id eq cartItemId) and (CartItems.cart_session_id eq cartId)
                    }
                }
                .singleOrNull() ?: return@transaction

            val quantity = item[CartItems.quantity]

            if (quantity > 1) {
                CartItems.update({ CartItems.cart_item_id eq cartItemId }) {
                    it[CartItems.quantity] = quantity - 1
                }
            } else {
                CartItems.deleteWhere {
                    CartItems.cart_item_id eq cartItemId
                }
            }
        }
    }

    fun getCartTotal(customerId: Int?, cartId: String): Double {
        return getCartItems(customerId, cartId).sumOf { it.subtotal }
    }

    fun mergeGuestCartToUser(cartId: String, customerId: Int) {
        transaction {
            val guestItems = CartItems.selectAll()
                .where { CartItems.cart_session_id eq cartId }

            guestItems.forEach { guestItem ->
                val productId = guestItem[CartItems.product_id]
                val guestQuantity = guestItem[CartItems.quantity]

                val existingUserItem = CartItems.selectAll()
                    .where {
                        (CartItems.customer_id eq customerId) and
                            (CartItems.product_id eq productId)
                    }
                    .singleOrNull()

                if (existingUserItem != null) {
                    val existingCartItemId = existingUserItem[CartItems.cart_item_id]
                    val existingQuantity = existingUserItem[CartItems.quantity]

                    CartItems.update({ CartItems.cart_item_id eq existingCartItemId }) {
                        it[quantity] = existingQuantity + guestQuantity
                    }

                    CartItems.deleteWhere {
                        CartItems.cart_item_id eq guestItem[CartItems.cart_item_id]
                    }
                } else {
                    CartItems.update({ CartItems.cart_item_id eq guestItem[CartItems.cart_item_id] }) {
                        it[CartItems.customer_id] = customerId
                        it[CartItems.cart_session_id] = null
                    }
                }
            }
        }
    }

    // Delete every item in cart belonging to that user
    fun clearCart(customerId: Int) {
        transaction {
            CartItems.deleteWhere { CartItems.customer_id eq customerId }
        }
    }
}
