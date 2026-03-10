package database

data class OrderData(
    val order_id: Int,
    val copy_id: Int,
    val customer_id: Int,
    val type: String,
    val email_address: String,
    val status: database.order_status
)
