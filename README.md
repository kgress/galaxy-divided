# Galaxy Divided

A fan-made, open-source digital adaptation of **Star Wars: The Deckbuilding Game**.

> **Status:** Early development (initial check-in). Features, schemas, and architecture are actively evolving.

## About

Galaxy Divided is built as a passion project to bring *Star Wars: The Deckbuilding Game* to life digitally using modern
Java backend tooling, PostgreSQL, and cloud-hosted game assets.

## Tech Stack (WIP)

- **Backend:** Java 25, Spring Boot 4.x
- **Frontend:** Thymeleaf
- **Database:** PostgreSQL 18, Flyway (for versioned schema and card data migrations)
- **Assets:** Amazon S3, Parameter Store, & CloudFront (`.webp` card assets)

## Required Tooling

- Docker 29.2.1
- Java 25
    - OpenJDK recommended
- Maven 3.9.12

## Quick Setup

1. Request Access to AWS with [these instructions](docs/SETUP.md#setting-up-aws-access).
2. Run the local dev setup script:
   ```bash
   ./init-local-dev.sh
   ```

If the quick setup does not work, for full setup instructions, see the [Full Setup Guide](docs/SETUP.md).

## Running the App

1. From the repository root, start PostgreSQL:

```
docker compose up -d
```

2. Create an IDE run configuration for GalaxyDividedApplication with the active Spring profile set to dev
3. Launch GalaxyDividedApplication from your IDE

During launch with the dev spring profile, two syncs will occur:

* CardData DB sync
* Asset downloads to local dir

Afterward, the app will be available and running on localhost:8080.

## License

All original source code in this repository is licensed under the **[MIT License](LICENSE)**.

## Disclaimer & Attribution

This is an unofficial, non-commercial fan project and is **not** affiliated with, endorsed by, sponsored by, or
specifically approved by Fantasy Flight Games, Lucasfilm Ltd., or The Walt Disney Company.

- **Star Wars**, all related characters, names, marks, emblems, and images are trademarks and copyrights of **Lucasfilm
  Ltd.** / **The Walt Disney Company**.
- **Star Wars: The Deckbuilding Game** and its game design, card mechanics, artwork, and terminology are owned by
  **Fantasy Flight Games** (and its respective licensors/partners).
- All third-party game assets used or referenced in this project remain the sole property of their respective copyright
  holders. The MIT License applies **only to the original source code** in this repository and does **not** grant any
  rights to third-party intellectual property or game assets.

If you are a rights holder and have any concerns regarding this project, please open an issue or reach out directly so
it can be addressed promptly.
