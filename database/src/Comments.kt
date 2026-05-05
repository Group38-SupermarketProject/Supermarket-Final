package database
import org.jetbrains.exposed.v1.core.Table

/**
 * Stores comments made by warehouse users
 *
 * Each row represents a comment
 */
object Comments : Table("Comments") {
    val comment_id = integer("id").autoIncrement()
    val text = varchar("text", MAX_VARCHAR_LENGTH)
    val user_id = integer("user_id")
    override val primaryKey = PrimaryKey(comment_id)
}
