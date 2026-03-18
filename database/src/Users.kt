package database

import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object Users : Table("users") {
    val user_id = integer("user_id").autoIncrement()
    val username = varchar("username", MAX_VARCHAR_LENGTH)
    val password = varchar("password", MAX_VARCHAR_LENGTH)
    val email_address = varchar("email_address", MAX_VARCHAR_LENGTH)
    val role = varchar("role", MAX_VARCHAR_LENGTH)
    val firstname = varchar("firstname", MAX_VARCHAR_LENGTH)
    val lastname = varchar("lastname", MAX_VARCHAR_LENGTH)
    val address = varchar("address", MAX_VARCHAR_LENGTH)
    val phone_number = varchar("phone_number", MAX_VARCHAR_LENGTH)
    val balance = double("balance").default(0.0)

    override val primaryKey = PrimaryKey(user_id)
}