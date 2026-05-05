package database
import org.jetbrains.exposed.v1.core.Table

/**
 * Stores where each stock entry is located and what product it is
 */
object Stock : Table("stock") {
    val stock_id = integer("stock_id").autoIncrement()
    val product_id = integer("product_id")
    val shelf = varchar("shelf", MAX_VARCHAR_LENGTH)
    override val primaryKey = PrimaryKey(stock_id)
}
