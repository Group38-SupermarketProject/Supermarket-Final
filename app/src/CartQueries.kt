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

/**
 * Provides database operations for managing shopping cart contents.
 *
 * All functions related to functions on the cart or obtaining product info related to it
 * authenticated users are identified by customerId
 * guest users are identified by a cartId session token
 *
 * Supports merging guest carts into user accounts upon login.
 */
object CartQueries {
    /**
     * Adds a product to the cart for either a logged-in user or a guest session.
     *
     * - If the product is not already in the cart, a new row is inserted.
     * - If it already exists, the quantity is incremented by 1.
     *
     * @param customerId The ID of the logged-in user(null for a guest)
     * @param cartId The session cart ID used for guest carts.
     * @param productId The product being added.
     */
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

    /**
     * Gets the items a customer or guest has put in their cart
     *
     * - If the customer is logged in, fetches from the DB using userId
     * - If the customer is a guest, fetches cart from DB using session cart ID
     *
     * @param customerId The ID of the logged-in user(null for a guest)
     * @param cartId The session cart ID used for guest carts.
     * @return A list of CartItemData representing the cart contents.
     */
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
                    )
                }
        }
    }

    /**
     * Removes a product from the cart for either a logged-in user or a guest session.
     *
     * If the product is in the cart, the row is deleted
     *
     * @param customerId The ID of the logged-in user(null for a guest)
     * @param cartId The session cart ID used for guest carts.
     * @param cartItemId The product being removed.
     */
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

    /**
     * increases quantity of a product in the cart for either a logged-in user or a guest session.
     *
     * - If it already exists, the quantity is incremented by 1.
     *
     * @param customerId The ID of the logged-in user(null for a guest)
     * @param cartId The session cart ID used for guest carts.
     * @param cartItemId The product being added.
     */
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

    /**
     * Adds a product to the cart for either a logged-in user or a guest session.
     *
     * - If the product quantity is already 1 in the cart, the row is delted.
     * - If it has quantity greater than 1, the quantity is decreased by 1.
     *
     * @param customerId The ID of the logged-in user(null for a guest)
     * @param cartId The session cart ID used for guest carts.
     * @param cartItemId The product being removed.
     */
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

    /**
     * Gets the total price of the cart for either a logged-in user or a guest session.
     *
     * @param customerId The ID of the logged-in user(null for a guest)
     * @param cartId The session cart ID used for guest carts.
     * @return A double representing the total cost of all products in an order
     */
    fun getCartTotal(customerId: Int?, cartId: String): Double {
        return getCartItems(customerId, cartId).sumOf { it.subtotal }
    }

    /**
     * Combines the guest cart with the user's account and inserts into cartItems DB table
     *
     * Gets items for a guest user and assigns them to the user
     * Removes gues items from database once assigned to user
     *
     * @param customerId The ID of the logged-in user(null for a guest)
     * @param cartId The session cart ID used for guest carts.
     */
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

    /**
     * Deletes every item in the cart belonging to a user
     *
     * Once an order has been checked out,
     * the cart is no longer stored as it has now become an order
     * All items are deleted from the cart corresponding to that user
     *
     * @param customerId The ID of the logged-in user(no longer null as this only happens after checkout)
     */
    fun clearCart(customerId: Int) {
        transaction {
            CartItems.deleteWhere { CartItems.customer_id eq customerId }
        }
    }
}
