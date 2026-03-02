package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object Warehouse_worker : Table("warehouse_worker") {
    val worker_id = integer("worker_id").autoIncrement()
    val warehouse_id = integer("warehouse_id")
    val firstname = varchar("firstname", MAX_VARCHAR_LENGTH)
    val lastname = varchar("lastname", MAX_VARCHAR_LENGTH)
    val address = varchar("address", MAX_VARCHAR_LENGTH)
    val email_address = varchar("email_address", MAX_VARCHAR_LENGTH)
    // Should be written as varchar instead of int as you can use +
    val phone_number = varchar("phone_number", MAX_VARCHAR_LENGTH)
    

    override val primaryKey = PrimaryKey(worker_id)
}