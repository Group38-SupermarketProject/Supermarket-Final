import org.jetbrains.exposed.v1.core.Table

const val MAX_VARCHAR_LENGTH = 128

// Stages of reservation
enum class ReservationStatus {
    ACTIVE,
    CANCELLED,
    COMPLETED,
    EXPIRED
}

object Orders : Table("orders") {
    val order_id = integer("id").autoIncrement()
    val copy_id = integer("copy_id")
    val customer_id = integer("customer_id")
    val date_purchased = ()
    val type = varchar("",MAX_VARCHAR_LENGTH)
    val email_address = varchar("email_address", MAX_VARCHAR_LENGTH)
    val status = enumerationByName("status", 20, ReservationStatus::class))

    override val primaryKey = PrimaryKey(order_id)
}