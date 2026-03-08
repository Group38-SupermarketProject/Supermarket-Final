package org.example

import database.Customer
import database.Users
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.insert

object CustomerQueries {
    fun getCustomerDetails(userId: Int): List<CustomerData> {

        return transaction {

            Customer.join(
                Users,
                JoinType.INNER,
                onColumn = Users.email_address,
                otherColumn = Customer.email_address
            )
                .selectAll()
                .where { Users.user_id eq userId }
                .map {

                    CustomerData(
                        customer_id = it[Customer.customer_id],
                        username = it[Users.username],
                        firstname = it[Customer.firstname],
                        lastname = it[Customer.lastname],
                        email_address = it[Customer.email_address],
                        address = it[Customer.address],
                        phone_number = it[Customer.phone_number]
                    )
                }
        }
    }

    fun createCustomer(firstname: String, lastname: String, email_address: String, address: String, phone_number: String){
        transaction{
            Customer.insert{
                it[Customer.firstname] = firstname
                it[Customer.lastname] = lastname
                it[Customer.email_address] = email_address
                it[Customer.address] = address
                it[Customer.phone_number] = phone_number
            }
        }
    }
}