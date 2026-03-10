package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object OrderProducts : Table("orderProducts") {
    val id = integer("id").autoIncrement()
    val order_id = integer("order_id")
    val product_id = integer("product_id")
    
    override val primaryKey = PrimaryKey(id)
}