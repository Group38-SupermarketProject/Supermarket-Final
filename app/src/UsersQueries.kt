package org.example

import database.Users
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

data class CustomerData(
    val user_id: Int,
    val username: String,
    val firstname: String,
    val lastname: String,
    val email_address: String,
    val address: String,
    val phone_number: String,
    val balance: Double
)

object UserQueries {

    fun login(username: String, password: String) =
        transaction {

            Users.selectAll()
                .where {
                    (Users.username eq username.lowercase()) and
                    (Users.password eq password.lowercase())
                }
                .singleOrNull()
        }

    fun userExists(username: String, email: String): Boolean {

        return transaction {

            Users.selectAll()
                .where {
                    (Users.username.lowerCase() eq username.lowercase()) or
                    (Users.email_address eq email)
                }
                .count() > 0
        }
    }

    fun createUser(
        username: String,
        password: String,
        email: String,
        firstname: String,
        lastname: String,
        address: String,
        phone_number: String
    ): Int {

        return transaction {

            Users.insert {

                it[Users.username] = username.lowercase()
                it[Users.password] = password.lowercase()
                it[Users.role] = "customer"
                it[Users.email_address] = email
                it[Users.firstname] = firstname
                it[Users.lastname] = lastname
                it[Users.address] = address
                it[Users.phone_number] = phone_number
                it[Users.balance] = 0.0

            } get Users.user_id
        }
    }

    fun getUserDetails(userId: Int): List<CustomerData> {

        return transaction {

            Users.selectAll()
                .where { Users.user_id eq userId }
                .map {
                    CustomerData(
                        user_id = it[Users.user_id],
                        username = it[Users.username],
                        firstname = it[Users.firstname],
                        lastname = it[Users.lastname],
                        email_address = it[Users.email_address],
                        address = it[Users.address],
                        phone_number = it[Users.phone_number],
                        balance = it[Users.balance]
                    )
                }
        }
    }

    fun getUserBalance(userId: Int): Double {

        return transaction {

            Users.selectAll()
                .where { Users.user_id eq userId }
                .single()[Users.balance]
        }
    }

    fun topUpBalance(userId: Int, amount: Double) {

        transaction {

            val currentBalance = Users.selectAll()
                .where { Users.user_id eq userId }
                .single()[Users.balance]

            Users.update({ Users.user_id eq userId }) {
                it[balance] = currentBalance + amount
            }
        }
    }

    fun deductBalance(userId: Int, amount: Double): Boolean {

        return transaction {

            val currentBalance = Users.selectAll()
                .where { Users.user_id eq userId }
                .single()[Users.balance]

            if (currentBalance < amount) {
                false
            } else {
                Users.update({ Users.user_id eq userId }) {
                    it[balance] = currentBalance - amount
                }
                true
            }
        }
    }
}