package database
import org.jetbrains.exposed.v1.core.Table

// Stages of the order
enum class OrderStatus {
    ORDERED,
    PREPARING,
    SHIPPING,
    CANCELLED,
    COMPLETED,
}

object Orders : Table("orders") {
    val order_id = integer("order_id").autoIncrement()
    val user_id = integer("user_id")
    val status = enumerationByName("status", 20, OrderStatus::class)

    // val date_purchased = ()

    override val primaryKey = PrimaryKey(order_id)
}
