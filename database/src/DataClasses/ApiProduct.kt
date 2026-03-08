import kotlinx.serialization.Serializable

// The format to which the DummyJSON data will use
@Serializable
data class ApiProduct(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val price: Double,
    val discountPercentage: Double,
    val rating: Double,
    val images: String
)

fun ApiProduct.toProductData(): ProductData {
    return ProductData(
        product_id = this.id,
        copy_id = 0,
        product_name = this.title,
        price = this.price,
        rating = this.rating,
        category = this.category,
        description = this.description,
        dietary_info = ""
    
    )
}