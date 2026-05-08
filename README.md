# Mosaico Supermarket

Mosaico is an online supermarket web application that incorporates e-commerce, warehouse operations, and sales analytics into a single system, allowing customers to place orders while supporting real-time stock management for staff.

## System Architecture Summary
The system is divided into three main subsystems:

### E-Commerce Layer
- Displays available products to customers  
- Supports shopping basket  
- Handles checkout and payment processing  
- Allows customers to view current and past orders  

### Warehouse Layer
- Displays complete order list  
- Supports mobile/tablet-based picking workflows  
- Handles stock updates 
- Updates orders and refunds where needed  

### Management & Marketing Layer
- Provides analytics dashboards that track:
  - Total sales  
  - Sales by category  
  - Best-selling products  
  - Trending products  
- Supports filtering and exporting reports

## Technical Stack
- Backend: Kotlin & Ktor
- Database: SQL Exposed ORM
- Templating Engine: Pebble
- Build Tool: Amper
- Serialization: kotlinx.serialization
- Authentication: Basic & OAuth
- Testing: Kotest

## Building & Running

This project is designed to run using GitHub Codespaces, so you don’t need to install anything locally. It works the same for all operating systems (Windows, macOS, Linux).

Once the codespace environment has fully loaded, you can execute the following commands in the terminal to run the project:

Make sure to run these lines in the **root directory** of the project. 

| Task            | Description      |
| -----------------|------------------ |
| `./amper test`  | Run the unit tests    |
| `./amper build` | Build the system |
| `./amper run`   | Run the server   |

If the server starts successfully, you'll see the following output in the terminal:

```
2024-12-04 14:32:45.584 [main] INFO  Application - Application started in 0.303 seconds.
2024-12-04 14:32:45.682 [main] INFO  Application - Responding at http://0.0.0.0:8080
```

You can now open the link to access the server. 

Don't worry if amper takes an extended period of time to download when you try run from a new codespace, this happens when amper initialises for the first time, it will be quicker in future.

## Accessing the system

To log in, use one of the preconfigured test accounts below:
| Role        | Username  | Password     |
|-------------|-----------|--------------|
| Customer    | test      | test123      |
| Marketing   | marketing | marketing123 |
| Warehouse   | warehouse | warehouse123 |
| Manager     | manager   | manager123   |

These are set up outside of the normal user verification for test purposes. To make your own new account, stronger validation will be expected.

We have also populated the database with some test orders under the customer account to help visualise how the site would look to an average user.

## Using the linter
To use the linter (ktlint), use the following command: `./ktlint`

## Using stripe payments
Currently, the system uses a stripe test environment to purchase orders.
### This provides 2 useful test cards:

| Card Purpose | Card number  | Date | CVC | ZIP |
|-------------|-----------|----------|---------|---------|
| Sufficient funds | 4242 4242 4242 4242 | 04/28 | 424 | 42424 |
| no funds | 4000 0000 0000 0002 | 04/28 | 424 | 42424 |

Both of these cards can be used to test our payments system for purchases and refunds.

## Users and System Roles

### Customer 
- Browse products
- Add items to cart
- Place orders

### Warehouse Picker
- View and process picking lists  

### Warehouse manager
- Update stock levels  
- Review stock errors highlighted by staff

### Marketing Manager
- View sales analytics  
- Monitor product performance  
- Identify trends and popular items

## The Design Process
- Further breakdown of the planning, design and devlopment process of this project can be found in the [**WIKI**](https://github.com/AntarticMokeys/Supermarket-Final/wiki) page associated with our repository
- Our [**Kanban Board**](https://github.com/users/AntarticMokeys/projects/2) in the Projects tab of the repository shows how we organised, assigned and communicated about issues
- The issues are tagged to help identify them
