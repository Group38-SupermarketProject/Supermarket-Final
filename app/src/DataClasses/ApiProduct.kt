/*Represents a product from DummyJSON data and converts it into our format*/

package database
import kotlinx.serialization.Serializable

// The format to which the DummyJSON data will use
@Serializable
data class ApiProduct(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val price: Double,
    //val discountPercentage: Double, --> I think it would be a good idea to add this
    val rating: Double,
    //val images: String
)

// Used to contain the product list from the API
@Serializable
data class ProductApiResponse(
    val products: List<ApiProduct>
)

// Conversion from API data format to our database format
fun ApiProduct.toProductData(): ProductData {
    return ProductData(
        product_id = this.id,
        copy_id = 0,
        product_name = this.title,
        price = this.price,
        rating = this.rating,
        category = this.category,
        description = this.description,
        //image_path = this.images.slice(0..20),
        dietary_info = ""
    )
}