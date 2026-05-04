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

/**
 * Provides database operations for user creation, and management
 * This includes:
 * - Signing up and logging users in
 * - Checking for existing accounts
 * - Retrieving and updating profile details
 * - Deleting user accounts
 */
object UserQueries {
    /**
     * Retrieves a user's details by username for login.
     *
     * @param username The username entered by the user.
     * @return The matching database row, or null if no user exists.
     *
     * Usernames are stored in lowercase, so the lookup is too
     */
    fun login(username: String) =
        transaction {
            Users.selectAll()
                .where {
                    (Users.username eq username.lowercase())
                }
                .singleOrNull()
        }

    /**
     * Checks whether a username or email address has already been used to sign up
     *
     * @param username The username to check.
     * @param email The email address to check.
     * @return True if either the username or email already exists.
     */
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

    /**
     * Creates a new user account with a securely hashed password.
     *
     * Password is securely hashed before storing the hash in the database. Password is not stored
     *
     * @param username The chosen username (stored in lowercase).
     * @param password The raw password, which will be hashed using scrypt.
     * @param email The user's email address.
     * @param firstname The user's first name.
     * @param lastname The user's last name.
     * @param address The user's address.
     * @param phone_number The user's phone number.
     * @param role The user's role (e.g., "customer", "marketing").
     * @return The generated user ID.
     */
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

    /**
     * Gets user details from the DB
     *
     * @param userId The ID of the user getting details
     * @return A list containing CustomerData, storing data from the datbase related to the specified user
     *
     * A list is returned for consistency with other query patterns,
     * even though only one user record will match.
     */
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

    /**
     * Gets user details via their email from the DB
     *
     * @param email_address The email of the user getting details
     * @return A list containing CustomerData?, storing data from the datbase related to the specified user
     *
     * A list is returned for consistency with other query patterns,
     * even though only one user record will match. It's a nullable
     * type as the user may not always appear.
     */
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

    /**
     * Deletes a user from the Users database.
     *
     * @param userId The ID of the user to delete.
     */
    fun deleteUser(userId: Int) =
        transaction {
            Users.deleteWhere { Users.user_id eq userId }
        }

    /**
     * Updates a user's profile information.
     *
     * Some details may be the same but are still sent to make sure the updated value is correct
     *
     * @param userId The ID of the user to update.
     * @param username The new username.
     * @param email_address The new email address.
     * @param firstname The new first name.
     * @param lastname The new last name.
     * @param address The new address.
     * @param phone_number The new phone number.
     *
     * Password changes are not included in this for security
     */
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

    /**
     * Updates a user's password for the reset password page. Finds user from their userID.
     *
     * @param userId The ID of the user to update.
     * @param new_password The new password.
     */
    fun updateUserPassword(userId: Int, new_password: String): Int {
        val hash = Password.hash(new_password).addRandomSalt(8).withScrypt()
        return transaction {
            Users.update({ Users.user_id eq userId }) {
                it[Users.password] = hash.result
            }
        }
    }
}
