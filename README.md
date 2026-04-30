# Mosaico Supermarket

This project was created using the [Ktor Project Generator](https://start.ktor.io).

Here are some useful links to get you started:

- [Ktor Documentation](https://ktor.io/docs/home.html)
- [Ktor GitHub page](https://github.com/ktorio/ktor)
- The [Ktor Slack chat](https://app.slack.com/client/T09229ZC6/C0A974TJ9). You'll need to [request an invite](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up) to join.


## Project Overview

Mosaico is an online supermarket web application that incorporates e-commerce, warehouse operations, and sales analytics into a single system, allowing customers to place orders while supporting real-time stock management for staff.

## Features

Here's a list of features included in this project:

| Name                                                                   | Description                                                                        |
| ------------------------------------------------------------------------|------------------------------------------------------------------------------------ |
| [Routing](https://start.ktor.io/p/routing)                             | Provides a structured routing DSL                                                  |
| [kotlinx.serialization](https://start.ktor.io/p/kotlinx-serialization) | Handles JSON serialization using kotlinx.serialization library                     |
| [Content Negotiation](https://start.ktor.io/p/content-negotiation)     | Provides automatic content conversion according to Content-Type and Accept headers |
| [Exposed](https://start.ktor.io/p/exposed)                             | Adds Exposed database to your application                                          |
| [Pebble](https://start.ktor.io/p/pebble)                               | Allows you to use Pebble templates as views within your application                |
| [Authentication](https://start.ktor.io/p/auth)                         | Provides extension point for handling the Authorization header                     |
| [Authentication Basic](https://start.ktor.io/p/auth-basic)             | Handles 'Basic' username / password authentication scheme                          |
| [Authentication OAuth](https://start.ktor.io/p/auth-oauth)             | Handles OAuth Bearer authentication scheme                                         |


## System Architecture Summary
The system is divided into three main subsystems:

### E-Commerce Layer
- Displays available products to customers  
- Supports shopping basket  
- Handles checkout and payment processing  
- Allows users to view current and past orders  

### Warehouse Layer
- Displays complete order list  
- Supports mobile/tablet-based picking workflows  
- Handles stock updates in real time  
- Manages substitutions and out-of-stock items  
- Updates orders dynamically and adjusts pricing where needed  

### Management & Marketing Layer
- Provides analytics dashboards that track:
  - Total sales  
  - Sales by category  
  - Best-selling products  
  - Trending products  
- Supports filtering, searching, and exporting reports

## Tech Stack
- Backend: Kotlin
- Database: SQL Exposed ORM
- Templating Engine: Pebble
- Build Tool: Amper
- Serialization: kotlinx.serialization
- Authentication: Basic & OAuth

## Building & Running

This project is designed to run using GitHub Codespaces, so you don’t need to install anything locally. It works the same for all operating systems (Windows, macOS, Linux).

Once the codespace environment has fully loaded, you can execute the following commands in the terminal to run the project:

Make sure to run these lines in the **root directory** of the project. 

| Task            | Description      |
| -----------------|------------------ |
| `./amper test`  | Run the tests    |
| `./amper build` | Build everything |
| `./amper run`   | Run the server   |

If the server starts successfully, you'll see the following output in the terminal:

```
2024-12-04 14:32:45.584 [main] INFO  Application - Application started in 0.303 seconds.
2024-12-04 14:32:45.682 [main] INFO  Application - Responding at http://0.0.0.0:8080
```

You can now open the link to access the server. 

## Users and System Roles

### Customer 
- Browse products
- Add items to cart
- Place orders

### Warehouse manager
- View and process picking lists  
- Update stock levels  
- Record substitutions and missing items   

### Marketing Manager
- View sales analytics  
- Monitor product performance  
- Identify trends and popular items

### Admin
- Manage system users and roles  
- Oversee system functionality

## Accessing the system

To log in, use one of the preconfigured test accounts below:
| Role        | Username | Password |
|-------------|----------|----------|
| Customer    | test    | test123      |
| Marketing   | marketing  | marketing123     |
| Warehouse   | warehouse      | warehouse123      |
| Manager   | manager      | manager123      |

## Using the linter
To use the linter (ktlint), use the following command: `./ktlint`
