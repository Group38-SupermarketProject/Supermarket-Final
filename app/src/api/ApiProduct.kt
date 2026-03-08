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