# finalmarket

This project was created using the [Ktor Project Generator](https://start.ktor.io).

Here are some useful links to get you started:

- [Ktor Documentation](https://ktor.io/docs/home.html)
- [Ktor GitHub page](https://github.com/ktorio/ktor)
- The [Ktor Slack chat](https://app.slack.com/client/T09229ZC6/C0A974TJ9). You'll need to [request an invite](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up) to join.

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

## Using the linter
To use the linter (ktlint), use the following command: `./ktlint`
