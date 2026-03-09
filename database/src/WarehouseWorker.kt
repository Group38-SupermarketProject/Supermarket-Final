package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object WarehouseWorker : Table("warehouseWorker") {
    val user_id = integer("user_id")
    val warehouse_id = integer("warehouse_id")
    
    override val primaryKey = PrimaryKey(user_id)
}