package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object Customer : Table("customer") {
    val customer_id = integer("customer_id").autoIncrement()
    val firstname = varchar("firstname", MAX_VARCHAR_LENGTH)
    val lastname = varchar("lastname", MAX_VARCHAR_LENGTH)
    val email_address = varchar("email_address", MAX_VARCHAR_LENGTH)
    val address = varchar("address", MAX_VARCHAR_LENGTH)
    val phone_number = varchar("phone_number", MAX_VARCHAR_LENGTH)

    override val primaryKey = PrimaryKey(customer_id)
}