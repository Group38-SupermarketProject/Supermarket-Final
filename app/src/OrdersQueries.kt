package org.example

import database.OrderProducts
import database.Orders
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.insert

object OrderQueries {

    fun getOrdersForUser(userId: Int): List<OrderData> {

        return transaction {

            Orders.selectAll()
                .where { Orders.user_id eq userId }
                .map {

                    OrderData(
                        order_id = it[Orders.order_id],
                        status = it[Orders.status]
                    )
                }
        }
    }

    fun createNewOrder(user_id: Int): Int {
        return transaction {

            Orders.insert {
                it[Orders.user_id] = user_id
                it[Orders.status] = database.order_status.ORDERED
            
            } get Orders.order_id
        }
    }

    fun addProductOrder(order_id: Int, product_id: Int){
        transaction{
            OrderProducts.insert{
                it[OrderProducts.order_id] = order_id
                it[OrderProducts.product_id] = product_id
            }
        }
    }
    
}