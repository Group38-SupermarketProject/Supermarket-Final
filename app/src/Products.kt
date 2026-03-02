import org.jetbrains.exposed.v1.core.Table

object Products : Table("products") {
    val productId = integer("productId").autoIncrement()
    val productName = varchar("productName",MAX_VARCHAR_LENGTH)
    val price = double("price")
    val category = varchar("category",MAX_VARCHAR_LENGTH)
    val dietaryInfo = varchar("dietaryInfo",MAX_VARCHAR_LENGTH)

    override val primaryKey = PrimaryKey(productId)
}