# EventQR backend

Java 17 and Spring Boot. PostgreSQL schema `eventqr`.

## Run on this computer (no Supabase)

    ./mvnw spring-boot:test-run "-Dspring-boot.run.main-class=com.eventqr.LocalDevApplication"

Uses a temporary database with sample data on http://localhost:8080. Data is lost when it stops. Sample accounts
(organizer, maria, lea, sam, john, alex, paolo, nina, carl, grace, all `@eventqr.test`) use the password in
`src/test/java/com/eventqr/LocalDevApplication.java`.

## Run on Supabase

1. Create a Supabase project. Under **Connect**, copy the **Session pooler** host and user (port 5432).
2. Copy `.env.example` to `.env` and fill it in. Never commit `.env`.
3. `./mvnw spring-boot:run` creates the schema and tables.

Optional sample data: add `EVENTQR_SEED_ENABLED=true` and `EVENTQR_SEED_PASSWORD` as environment variables for one run.

Do not add `eventqr` to **Exposed schemas** in Supabase's API settings. The Android app talks only to this backend.

## Test

    ./mvnw test

Tests use a temporary PostgreSQL and never read `.env`.
