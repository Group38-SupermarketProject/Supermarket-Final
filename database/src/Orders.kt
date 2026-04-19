package database
import org.jetbrains.exposed.v1.core.Table

// Stages of the order
enum class OrderStatus {
    ORDERED,
    SHIPPING,
    PARTIAL,
    CANCELLED,
    COMPLETED,
}

object Orders : Table("orders") {
    val order_id = integer("order_id").autoIncrement()
    val user_id = integer("user_id")
    val status = enumerationByName("status", 20, OrderStatus::class)
    val paymentIntent_id = varchar("paymentIntent_id", MAX_VARCHAR_LENGTH)

    // val date_purchased = ()

    override val primaryKey = PrimaryKey(order_id)
}
