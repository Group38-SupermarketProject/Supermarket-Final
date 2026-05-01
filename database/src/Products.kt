package database
import org.jetbrains.exposed.v1.core.Table

/**
 * Stores values related to each product on the website
 *
 * For our implementation most of these values are stripped from the dummy API
 */
object Products : Table("products") {
    val product_id = integer("product_id").autoIncrement()
    val product_name = varchar("product_name", MAX_VARCHAR_LENGTH)
    val price = double("price")
    val rating = double("rating")
    val category = varchar("category", MAX_VARCHAR_LENGTH)
    val description = varchar("description", MAX_VARCHAR_LENGTH)
    val image_path = varchar("image_path", MAX_VARCHAR_LENGTH) // If some items don't have an image
    val tags = varchar("tags", MAX_VARCHAR_LENGTH)
    override val primaryKey = PrimaryKey(product_id)
}
