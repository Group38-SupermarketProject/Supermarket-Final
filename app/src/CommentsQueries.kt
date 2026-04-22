package org.example

import database.CommentData
import database.Comments
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object CommentsQueries {
    fun createComment(userId: Int, text: String) {
        transaction {
            Comments.insert {
                it[Comments.user_id] = userId
                it[Comments.text] = text
            }
        }
    }

    fun getComments(): List<CommentData> {
        return transaction {
            Comments
                .selectAll()
                .map { row ->
                    CommentData(
                        comment_id = row[Comments.comment_id],
                        user_id = row[Comments.user_id],
                        text = row[Comments.text],
                    )
                }
        }
    }

    fun deleteComment(comment_id: Int) {
        transaction {
            Comments.deleteWhere { Comments.comment_id eq comment_id }
        }
    }

    fun clearUserComments(userId: Int) {
        transaction {
            Comments.deleteWhere { Comments.user_id eq userId }
        }
    }
}
