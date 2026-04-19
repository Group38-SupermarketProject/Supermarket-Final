package database

data class CommentData(
    val comment_id: Int,
    val text: String,
    val user_id: Int,
)
