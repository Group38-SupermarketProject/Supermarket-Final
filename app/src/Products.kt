import org.jetbrains.exposed.v1.core.Table

object Products : Table("products") {
    val product_id = integer("product_id").autoIncrement()
    val copy_id = integer("copy_id")
    val product_name = varchar("product_name",MAX_VARCHAR_LENGTH)
    val price = double("price")
    val rating = integer("rating")
    val category = varchar("category",MAX_VARCHAR_LENGTH)
    val description = varchar("description", MAX_VARCHAR_LENGTH)
    val dietaryInfo = varchar("dietaryInfo",MAX_VARCHAR_LENGTH)

    override val primaryKey = PrimaryKey(productId)
}