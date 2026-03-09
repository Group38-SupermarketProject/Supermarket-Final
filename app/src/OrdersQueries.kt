package org.example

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
}