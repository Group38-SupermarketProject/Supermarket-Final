/*Code that can be used to create a test database. Only needs to be run once to make a database.
transaction {
Products.insert {
    it[productName] = "Chocolate"
    it[price] = 1.50
    it[category] = "Confectionary"
    it[dietaryInfo] = "vegan"
    }

Products.insert {
    it[productName] = "Lettuce"
    it[price] = 0.99
    it[category] = "Vegetable"
    it[dietaryInfo] = "N/A"
    }

Products.insert {
    it[productName] = "Bread"
    it[price] = 2.00
    it[category] = "Bakery"
    it[dietaryInfo] = "Gluten-Free"
    }

Products.insert {
    it[productName] = "Yoghurt"
    it[price] = 1.39
    it[category] = "Dairy"
    it[dietaryInfo] = "Vegetarian, Vegan"
    }

Users.insert {
    it[name] = "admin"
    it[password] = "admin123"
    it[role] = "staff"
    }
}

*/