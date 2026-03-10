package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object Stock : Table("stock") {
    val stock_id = integer("stock_id").autoIncrement()
    val product_id = integer("product_id")
    val warehouse_id = integer("warehouse_id")
    val shelf = varchar("shelf", MAX_VARCHAR_LENGTH)
    val status_ordered = bool("status_ordered")

    override val primaryKey = PrimaryKey(stock_id)
    
}