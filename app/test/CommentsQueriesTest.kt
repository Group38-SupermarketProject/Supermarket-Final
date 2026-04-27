package test

import org.example.CommentsQueries
import database.Comments
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import com.password4j.Password
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.deleteAll
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.core.lowerCase

class CommentsQueriesTest : FunSpec({

    beforeSpec {
        Database.connect(
            url = "jdbc:h2:mem:userlogin;DB_CLOSE_DELAY=-1;",
            driver = "org.h2.Driver"
        )

        transaction {
            SchemaUtils.create(Comments)
        }
    }

    beforeTest {
        transaction {
            Comments.deleteAll()

            Comments.insert {
                it[user_id] = 1
                it[text] = "Test 1"
            }

            Comments.insert {
                it[user_id] = 2
                it[text] = "Test 2"
            }

            Comments.insert {
                it[user_id] = 3
                it[text] = "Test 3"
            }
        }
    }
    // createComments
    test("createComment should add comment to the database") {
        CommentsQueries.createComment(4, "Test 4")
        val results = transaction{Comments.selectAll().count()}
        results shouldBe 4
    }

    // get all comments tests
    test("GetComments should return all comments") {
        val results = CommentsQueries.getComments()
        results shouldHaveSize 3
    }

    test("GetComments should return empty list if there are no comments") {
        transaction{Comments.deleteAll()}
        val results = CommentsQueries.getComments()
        results shouldHaveSize 0
    }

    //delete comments tests
    test("The correct comment for the id should be deleted") {
        CommentsQueries.deleteComment(2)
        val results = transaction{Comments.selectAll().where{Comments.comment_id eq 2}.toList()}
        results shouldHaveSize 0
    }

    test("No error should happen if delete happens when no comments exist") {
        transaction{Comments.deleteAll()}
        CommentsQueries.deleteComment(2)
        val results = transaction{Comments.selectAll().toList()}
        results shouldHaveSize 0
    }

    test("Delete all should delete all comments related to  1 user") {
        CommentsQueries.clearUserComments(2)
        val results = transaction{Comments.selectAll().toList()}
        results shouldHaveSize 2
    }
})