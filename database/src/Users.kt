package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object Users : Table("users") {
    val user_id = integer("user_id").autoIncrement()
    val username = varchar("username",MAX_VARCHAR_LENGTH)
    val password = varchar("password",MAX_VARCHAR_LENGTH)
    val email_address = varchar("email_address", MAX_VARCHAR_LENGTH)
    val role = varchar("role",MAX_VARCHAR_LENGTH)

    override val primaryKey = PrimaryKey(user_id)
}