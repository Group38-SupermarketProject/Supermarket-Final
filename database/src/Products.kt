package database
import org.jetbrains.exposed.v1.core.Table
import database.MAX_VARCHAR_LENGTH

object Products : Table("products") {
    val product_id = integer("product_id").autoIncrement()
    val copy_id = integer("copy_id")
    val product_name = varchar("product_name",MAX_VARCHAR_LENGTH)
    val price = double("price")
    val rating = double("rating")
    val category = varchar("category",MAX_VARCHAR_LENGTH)
    val description = varchar("description", MAX_VARCHAR_LENGTH)
    //val image_path = varchar("image_path", MAX_VARCHAR_LENGTH)//.nullable() // If some items don't have an image
    val dietary_info = varchar("dietary_info",MAX_VARCHAR_LENGTH)

    override val primaryKey = PrimaryKey(product_id)
}