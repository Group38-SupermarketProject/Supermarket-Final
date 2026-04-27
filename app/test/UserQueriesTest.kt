package test

import org.example.UserQueries
import database.Users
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

class UserQueriesTest : FunSpec({

    beforeSpec {
        Database.connect(
            url = "jdbc:h2:mem:userlogin;DB_CLOSE_DELAY=-1;",
            driver = "org.h2.Driver"
        )

        transaction {
            SchemaUtils.create(Users)
        }
    }

    beforeTest {
        transaction {
            Users.deleteAll()

            Users.insert {
                it[user_id] = 1
                it[username] = "test"
                it[password] = "pretend hash"
                it[email_address] = "example@email.com"
                it[firstname] = "Ash"
                it[lastname] = "Kaughtem"
                it[address] = "Pallet Street"
                it[phone_number] = "123456789"
                it[role] = "customer"
            }
        }
    }

    // login test
    test("login returns user when username exists") {
        val user = UserQueries.login("test")
        user?.get(Users.username) shouldBe "test"
    }

    test("login returns null when username does not exist") {
        val user = UserQueries.login("incognito")
        user shouldBe null
    }

    //username exists tests
    test("userExists returns true when username or email exists") {
        UserQueries.userExists("test", "example@huh.com") shouldBe true
        UserQueries.userExists("idk", "example@email.com") shouldBe true
    }

    test("userExists returns false when neither login method exists") {
        UserQueries.userExists("imposter", "fake@example.com") shouldBe false
    }

    // creating user tests
    test("createUser inserts user with hashed password") {
        val id = UserQueries.createUser(
            username = "hash",
            password = "hashTest",
            email = "Hash@example.com",
            firstname = "potato",
            lastname = "fried",
            address = "mash street",
            phone_number = "07915 424242",
            role = "customer"
        )

        val row = transaction {
            Users.selectAll().where { Users.user_id eq id }.single()
        }

        val storedHash = row[Users.password]

        storedHash.shouldNotBeEmpty()
        Password.check("hashTest", storedHash).withScrypt() shouldBe true
    }

    //user details test
    test("getUserDetails returns correct user information") {
        val results = UserQueries.getUserDetails(1)
        results shouldHaveSize 1
        results.first().username shouldBe "test"
    }

    test("getUserDetails returns empty list for unknown user") {
        val results = UserQueries.getUserDetails(50)
        results shouldHaveSize 0
    }

    //update test
    test("updateUser updates all fields correctly") {
    UserQueries.updateUser(
        userId = 1,
        username = "newname",
        email_address = "new@test.com",
        firstname = "New",
        lastname = "Test",
        address = "Yay",
        phone_number = "07557 909090"
    )

    val row = transaction {
        Users.selectAll().where { Users.user_id eq 1 }.single()
    }

    row[Users.username] shouldBe "newname"
    row[Users.email_address] shouldBe "new@test.com"
    row[Users.firstname] shouldBe "New"
    row[Users.lastname] shouldBe "Test"
    row[Users.address] shouldBe "Yay"
    row[Users.phone_number] shouldBe "07557 909090"
}
// delete user test
test("deleteUser removes the user") {
    UserQueries.deleteUser(1)

    val count = transaction {
        Users.selectAll().where { Users.user_id eq 1 }.count()
    }

    count shouldBe 0
}
})
