import org.jetbrains.exposed.v1.core.Table

const val MAX_VARCHAR_LENGTH = 128

object Users : Table("users") {
    val userId = integer("id").autoIncrement()
    val name = varchar("name",MAX_VARCHAR_LENGTH)
    val password = varchar("password",MAX_VARCHAR_LENGTH)
    val type = varchar("role",MAX_VARCHAR_LENGTH)
    val email_address = varchar("email_address", MAX_VARCHAR_LENGTH)

    override val primaryKey = PrimaryKey(userId)
}