# Battle of Code: Backend

Spring Boot 3.2 (Java 17), PostgreSQL, Liquibase, Spring Security with JWT, and Rhino for sandboxed
problem generators.

## Configuration

Spring reads environment variables. Every setting is listed in [.env.example](.env.example).

| Variable | Default | Notes |
|----------|---------|-------|
| `SPRING_PROFILES_ACTIVE` | `local` | `local` for development; `dev` for deployments (Docker) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | local: `jdbc:postgresql://localhost:5432/Comp`, `root`, `changeme` | required in `dev` |
| `JWT_SECRET` | local: a development-only key | **required** outside `local`; base64, at least 32 bytes |
| `JWT_EXPIRATION` / `JWT_REFRESH_EXPIRATION` | 15 min / 7 days | in milliseconds |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | comma separated |
| `ADMIN_USERNAME`, `ADMIN_PASSWORD`, `ADMIN_EMAIL` | empty | creates the first admin if none exists |
| `GENERATOR_TIMEOUT_MS`, `GENERATOR_MAX_INSTRUCTIONS`, `GENERATOR_MAX_OUTPUT_CHARS` | 2000, 50M, 100000 | sandbox limits |

## Run

```bash
./mvnw spring-boot:run           # local profile; needs PostgreSQL (see ../docker-compose-local.yaml)
docker compose up --build        # API and PostgreSQL; needs JWT_SECRET
```

The API is served under `/api`; Swagger UI is at `/api/swagger-ui.html`, and is off in the `dev` profile
unless `SWAGGER_ENABLED=true`.

## Tests

```bash
./mvnw test     # unit tests: generator sandbox, answer matching, JWT filter
./mvnw verify   # and integration tests
```

- `ApiFlowIntegrationTest` drives the API over HTTP against the Liquibase schema on H2.
- `PostgresSchemaIT` starts an embedded PostgreSQL (no Docker needed), validates the entities against the
  schema, and runs the queries whose behaviour differs between databases.

## API overview

All responses use snake_case. Single results are `{ "data": … }`; pages are
`{ "data": [...], "total_count": n, "meta": { page, size, total_pages } }`. Errors are
`{ timestamp, status, error, message, path, errors? }`.

| Area | Endpoints |
|------|-----------|
| Auth | `POST /auth/signup` (201, 409 on duplicates) · `POST /auth/signin` · `POST /auth/refreshtoken` (single use) · `POST /auth/logout` |
| Problems | `GET /problems?type&difficulty&search&mine&page&size&sortBy&sortDir` · `GET /problems/{id}` · `POST`/`PUT`/`DELETE /problems[/{id}]` (moderators: own problems only; admins: all) · `POST /problems/preview` |
| Solving | `GET /problems/{id}/input` (your personal input) · `POST /problems/submit` · `GET /problems/{id}/status` · `GET /problems/submissions` |
| Rankings | `GET /rankings?country&establishment` · `/rankings/me` · `/rankings/countries` · `/rankings/user/{id}` |
| Users | `GET`/`PUT /users/me` · `PUT /users/me/password` · `GET /users/{username}` |
| Admin | `GET /admin/stats` · `GET /admin/users?q` · `PUT /admin/users/{id}/roles` |

Problem generators are documented in [../docs/generators](../docs/generators/README.md).
