package org.example

import database.Users
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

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

    fun createUser(username: String, password: String, email: String): Int {

        return transaction {

            Users.insert {

                it[Users.username] = username.lowercase()
                it[Users.password] = password.lowercase()
                it[Users.role] = "customer"
                it[Users.email_address] = email

            } get Users.user_id
        }
    }
}