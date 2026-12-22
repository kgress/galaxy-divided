# Galaxy Divided

A fan-made, open-source digital adaptation of **Star Wars: The Deckbuilding Game**.

> **Status:** Early development (initial check-in). Features, schemas, and architecture are actively evolving.

## About the Project

Galaxy Divided is built as a passion project to bring *Star Wars: The Deckbuilding Game* to life digitally using modern Java backend tooling, PostgreSQL, and cloud-hosted game assets.

## Tech Stack (WIP)

- **Backend:** Java 25, Spring Boot
- **Database:** PostgreSQL, Flyway (for versioned schema and card data migrations)
- **Assets:** Amazon S3 & CloudFront (`.webp` card assets)

## Dev Setup

- Install Docker Desktop and run a local PostgreSQL instance with the `galaxydivided` database.
- Create a local `application-dev.yml` file in `src/main/resources/` (keep it out of Git if you change credentials):

    ```yaml
    spring:
      datasource:
        url: jdbc:postgresql://localhost:5432/galaxydivided
        username: { localUsername }
        password: { localPassword }
        driver-class-name: org.postgresql.Driver
    ```

- In the IDE, set the active Spring profile to `dev`.
- In the terminal, navigate to the root project for galaxy divided and run `docker compose up -d`
- Start the app and open `http://localhost:8080`.

## License

All original source code in this repository is licensed under the **[MIT License](LICENSE)**.

## Disclaimer & Attribution

This is an unofficial, non-commercial fan project and is **not** affiliated with, endorsed by, sponsored by, or specifically approved by Fantasy Flight Games, Lucasfilm Ltd., or The Walt Disney Company.

- **Star Wars**, all related characters, names, marks, emblems, and images are trademarks and copyrights of **Lucasfilm Ltd.** / **The Walt Disney Company**.
- **Star Wars: The Deckbuilding Game** and its game design, card mechanics, artwork, and terminology are owned by **Fantasy Flight Games** (and its respective licensors/partners).
- All third-party game assets used or referenced in this project remain the sole property of their respective copyright holders. The MIT License applies **only to the original source code** in this repository and does **not** grant any rights to third-party intellectual property or game assets.

If you are a rights holder and have any concerns regarding this project, please open an issue or reach out directly so it can be addressed promptly.
