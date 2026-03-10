/*Code that can be used to create a test database. Only needs to be run once to make a database.

 transaction {
Users.insert {
    it[username] = "admin"
    it[password] = "admin123"
    it[email_address] = "example@test.com"
    it[role] = "staff"
    it[firstname] = "tester"
    it[lastname] = "testerson"
    it[address] = "Test Street"
    it[phone_number] = "+44 00000000"
    }
}
*/