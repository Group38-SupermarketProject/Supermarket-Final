package org.example
import com.password4j.Password
import database.PasswordTokens
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object PasswordTokensQueries {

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

    fun getResetToken(token: String) {
        return transaction {
            PasswordTokens.selectAll()
                .where { PasswordTokens.token eq token }
        }
    }

    // So same token can't be used twice
    fun deleteResetToken(token: String) {
        return transaction {
            PasswordTokens.deleteWhere { PasswordTokens.token eq token }
        }
    }

    fun getUserIdFromToken(token: String): Int? {
        return transaction {
            PasswordTokens.selectAll()
                .where { PasswordTokens.token eq token }
                .singleOrNull()
                ?.get(PasswordTokens.user_id)
        }
    }
}
