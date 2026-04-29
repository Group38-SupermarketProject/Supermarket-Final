package database

import org.jetbrains.exposed.v1.core.Table

// No unique ID needed for this table as we will search for it via the unique token generated.
object PasswordTokens : Table("PasswordTokens") {

    val user_id = integer("user_id")
    val token = varchar("token", MAX_VARCHAR_LENGTH)
    val token_expiry = long("token_expiry")

}
