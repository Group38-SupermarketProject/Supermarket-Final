package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object Warehouse : Table("warehouse") {
    val warehouse_id = integer("warehouse_id").autoIncrement()
    val location = varchar("location", MAX_VARCHAR_LENGTH)

    override val primaryKey = PrimaryKey(warehouse_id)
    
}