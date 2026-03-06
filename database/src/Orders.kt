package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

// Stages of the order
enum class order_status {
    ORDERED,
    PREPARING,
    SHIPPING,
    CANCELLED,
    COMPLETED
}

object Orders : Table("orders") {
    val order_id = integer("id").autoIncrement()
    val copy_id = integer("copy_id")
    val customer_id = integer("customer_id")
    //val date_purchased = ()
    val type = varchar("type",MAX_VARCHAR_LENGTH)
    val email_address = varchar("email_address", MAX_VARCHAR_LENGTH)
    val status = enumerationByName("status", 20, order_status::class)

    override val primaryKey = PrimaryKey(order_id)
}