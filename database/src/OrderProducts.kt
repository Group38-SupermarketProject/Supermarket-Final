package database
import org.jetbrains.exposed.v1.core.Table

/**
 * A junction table that joins Products and Orders
 *
 * Each row represents a single item in an order, storing the product and which order
 */
object OrderProducts : Table("orderProducts") {
    val id = integer("id").autoIncrement()
    val order_id = integer("order_id")
    val product_id = integer("product_id")
    override val primaryKey = PrimaryKey(id)
}
