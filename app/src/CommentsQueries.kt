package org.example

import database.CommentData
import database.Comments
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Provides database operations for creating, retrieving, and deleting user comments.
 *
 * All functions operate on the Comments table
 */
object CommentsQueries {
    /**
     * Inserts a new comment into the database.
     *
     * @param user_id The ID of the user creating the comment.
     * @param text The text content of the comment.
     */
    fun createComment(user_id: Int, text: String) {
        transaction {
            Comments.insert {
                it[Comments.user_id] = user_id
                it[Comments.text] = text
            }
        }
    }

    /**
     * Gets all comments from the database.
     *
     * @return A list of CommentData representing all the comments in the comments database
     */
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

    /**
     * Deletes a comment from the database.
     *
     * @param comment_id The ID for the commment to be deleted
     */
    fun deleteComment(comment_id: Int) {
        transaction {
            Comments.deleteWhere { Comments.comment_id eq comment_id }
        }
    }

    /**
     * Deletes all comments for a user
     *
     * For use when deleting an account to make sure data related to deleted accounts is scrapped
     *
     * @param userId The ID of the user who msy have made comments.
     */
    fun clearUserComments(user_id: Int) {
        transaction {
            Comments.deleteWhere { Comments.user_id eq user_id }
        }
    }
}
