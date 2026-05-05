package database
import org.jetbrains.exposed.v1.core.Table

/**
 * Respresents the status values an order can take in its life cycle
 */
enum class OrderStatus {
    ORDERED,
    SHIPPING,
    PARTIAL,
    CANCELLED,
    COMPLETED,
}

/**
 * Stores customer orders and their current status.
 *
 * Each row represents a single order placed by a user
 * Orders track UserID, order Status and the payment intent id from the purchasing
 */
object Orders : Table("orders") {
    val order_id = integer("order_id").autoIncrement()
    val user_id = integer("user_id")
    val status = enumerationByName("status", 20, OrderStatus::class)
    val paymentIntent_id = varchar("paymentIntent_id", MAX_VARCHAR_LENGTH)

    // val date_purchased = ()

    override val primaryKey = PrimaryKey(order_id)
}
