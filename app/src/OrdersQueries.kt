package org.example

import database.ProductData
import database.OrderData
import database.Orders
import database.Users
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

// Joins Orders table with Users table, filters it and 
// returns a list of OrderData objects

object OrderQueries {

    fun getOrdersForUser(userId: Int): List<OrderData> {

        return transaction {

            Orders.join(
                Users,
                JoinType.INNER,
                onColumn = Orders.customer_id,
                otherColumn = Users.user_id
            )
                .selectAll()
                .where { Orders.customer_id eq userId }
                .map {

                    OrderData(
                        order_id = it[Orders.order_id],
                        copy_id = it[Orders.copy_id],
                        customer_id = it[Orders.customer_id],
                        type = it[Orders.type],
                        email_address = it[Orders.email_address],
                        status = it[Orders.status]
                    )
                }
        }
    }
}