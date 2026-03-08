/*Code that can be used to create a test database. Only needs to be run once to make a database.
transaction {
Products.insert{
    it[copy_id] = 1
    it[product_name] = "chocolate"
    it[price] = 1.50
    it[rating] = 5
    it[category] = "Confectionary"
    it[description] = "Snackies"
    it[dietary_info] = "vegan"
    }

Products.insert{
    it[copy_id] = 2
    it[product_name] = "Lettuce"
    it[price] = 0.80
    it[rating] = 3
    it[category] = "vegetables"
    it[description] = "Home grown lettuce leaves"
    it[dietary_info] = "Suitable for all"
    }

Products.insert{
    it[copy_id] = 4
    it[product_name] = "bread"
    it[price] = 2.00
    it[rating] = 3
    it[category] = "bakery"
    it[description] = "home made luxury loaf of bread"
    it[dietary_info] = "Gluten-free"
    }

Users.insert {
    it[username] = "admin"
    it[password] = "admin123"
    it[email_address] = "example@test.com"
    it[role] = "staff"
    }

Orders.insert{
    it[copy_id] = 1
    it[customer_id] = 1
    //it[data_purchased] = ???
    it[type] = "Food shop"
    it[email_address] = "example@test.com"
    it[status] = order_status.ORDERED
    }

Customer.insert{
    it[firstname] = "tester"
    it[lastname] = "testerson"
    it[email_address] = "example@test.com"
    it[address] = "Test Street"
    it[phone_number] = "+44 00000000"
    }

}


*/