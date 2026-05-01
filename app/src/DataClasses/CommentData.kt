package database

/**
 * Represents the data for a comment from the database.
 *
 * This is typically used when warehouse staff comment on an error
 */
data class CommentData(
    val comment_id: Int,
    val text: String,
    val user_id: Int,
)
