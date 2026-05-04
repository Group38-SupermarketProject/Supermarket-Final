package org.example
import com.password4j.Password
import database.Users
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

object UserQueries {
    fun login(username: String) =
        transaction {
            Users.selectAll()
                .where {
                    (Users.username eq username.lowercase())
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

    fun createUser(username: String, password: String, email: String, firstname: String, lastname: String, address: String, phone_number: String, role: String): Int {
        val hash = Password.hash(password).addRandomSalt(8).withScrypt()

        return transaction {
            Users.insert {
                it[Users.username] = username.lowercase()
                it[Users.password] = hash.result
                it[Users.role] = role
                it[Users.email_address] = email
                it[Users.firstname] = firstname
                it[Users.lastname] = lastname
                it[Users.address] = address
                it[Users.phone_number] = phone_number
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
                    )
                }
        }
    }

    fun getUserEmail(email_address: String): CustomerData? {
        return transaction {
            Users.selectAll()
                .where { Users.email_address eq email_address }
                .map {
                    CustomerData(
                        user_id = it[Users.user_id],
                        username = it[Users.username],
                        firstname = it[Users.firstname],
                        lastname = it[Users.lastname],
                        email_address = it[Users.email_address],
                        address = it[Users.address],
                        phone_number = it[Users.phone_number],
                    )
                }
                .singleOrNull()
        }
    }

    fun deleteUser(userId: Int) =
        transaction {
            Users.deleteWhere { Users.user_id eq userId }
        }

    fun updateUser(
        userId: Int,
        username: String,
        email_address: String,
        firstname: String,
        lastname: String,
        address: String,
        phone_number: String,
    ) = transaction {
        Users.update({ Users.user_id eq userId }) {
            it[Users.username] = username
            it[Users.email_address] = email_address
            it[Users.firstname] = firstname
            it[Users.lastname] = lastname
            it[Users.address] = address
            it[Users.phone_number] = phone_number
        }
    }

    fun updateUserPassword(userId: Int, new_password: String): Int { 
        val hash = Password.hash(new_password).addRandomSalt(8).withScrypt()
        return transaction {
            Users.update({ Users.user_id eq userId }) {
                it[Users.password] = hash.result
            }
        }
    }
}
