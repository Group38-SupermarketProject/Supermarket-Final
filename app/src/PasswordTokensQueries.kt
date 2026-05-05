package org.example
import database.PasswordTokens
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Provides database operations for password reset tokens
 *
 * This includes:
 * - Creating reset tokens
 * - Fetching a reset token
 * - Deleting a reset token
 * - Fetching a userID from a reset token
 */
object PasswordTokensQueries {

    /**
     * Creates a password reset token
     *
     * @param userId of the user requesting the password reset
     * @param token to be stored
     */
    fun createResetToken(userId: Int, token: String) {
        // temporary value
        val token_expiry = 15L

        return transaction {
            PasswordTokens.insert {
                it[PasswordTokens.user_id] = userId
                it[PasswordTokens.token] = token
                it[PasswordTokens.token_expiry] = token_expiry
            }
        }
    }

    /**
     * Fetch the password reset token
     *
     * @param token of the user stored in the DB
     */
    fun getResetToken(token: String) {
        return transaction {
            PasswordTokens.selectAll()
                .where { PasswordTokens.token eq token }
        }
    }

    /**
     * Delete the specified password reset token once it has been used
     *
     * @param token of the user to be deleted
     */
    fun deleteResetToken(token: String) {
        return transaction {
            PasswordTokens.deleteWhere { PasswordTokens.token eq token }
        }
    }

    /**
     * Fetches the userID from token input
     *
     * @param token The user token input to find the userID associated with it in the table
     * @return Nullable Int due to there may not be a userID associated with the given token
     */
    fun getUserIdFromToken(token: String): Int? {
        return transaction {
            PasswordTokens.selectAll()
                .where { PasswordTokens.token eq token }
                .singleOrNull()
                ?.get(PasswordTokens.user_id)
        }
    }
}
