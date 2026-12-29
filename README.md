# Film Festival Submission Portal (Spring Boot Lab 03)

REST API for managing filmmaker profiles and draft film entries with Jakarta Bean Validation, PostgreSQL-backed pagination, custom exceptions, and centralized error handling.

## Stack

- Java 25
- Spring Boot 4.1.2 (WebMVC, Data JPA, Jakarta Bean Validation, Jackson 3.1.7)
- PostgreSQL

## Setup and Database

1. Start PostgreSQL and create the database:

```bash
createdb film_festival_db
```

2. Default configuration in `src/main/resources/application.properties`:

```properties
spring.application.name=Film Festival Submission Portal
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/film_festival_db}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

Override `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` via environment variables if your local PostgreSQL setup differs.

3. Build, test, and run:

```bash
mvn clean package
java -jar target/film-festival-submission-portal-0.0.1-SNAPSHOT.jar
```

The API runs on `http://localhost:8080`.

## API Endpoints

All collection endpoints accept `page` (default `0`, minimum `0`) and `size` (default `10`, range `1–100`), sort consistently by generated `id` ascending, and return `FilmmakerProfilePageResponse` or `FilmEntryPageResponse`.

### Filmmaker Profiles (`/api/profiles`)

| Method | Path | Return DTO | Status Codes |
|---|---|---|---|
| `POST` | `/api/profiles` | `FilmmakerProfileResponse` | `201`, `400`, `409` |
| `GET` | `/api/profiles?page=0&size=10` | `FilmmakerProfilePageResponse` | `200`, `400` |
| `GET` | `/api/profiles/{id}` | `FilmmakerProfileResponse` | `200`, `400`, `404` |
| `PUT` | `/api/profiles/{id}` | `FilmmakerProfileResponse` | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `FilmmakerProfileResponse` | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...&page=0&size=10` | `FilmmakerProfilePageResponse` | `200`, `400` |

### Film Entries (`/api/listings`)

| Method | Path | Return DTO | Status Codes |
|---|---|---|---|
| `POST` | `/api/listings` | `FilmEntryResponse` | `201`, `400`, `404` |
| `GET` | `/api/listings?page=0&size=10` | `FilmEntryPageResponse` | `200`, `400` |
| `GET` | `/api/listings/{id}` | `FilmEntryResponse` | `200`, `400`, `404` |
| `PUT` | `/api/listings/{id}` | `FilmEntryResponse` | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `FilmEntryResponse` | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag=...&page=0&size=10` | `FilmEntryPageResponse` | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}?page=0&size=10` | `FilmEntryPageResponse` | `200`, `400`, `404` |

## Validation, Pagination, and PATCH Rules

- **Create & Replace DTOs:**
  - `name` / `title`: required, nonblank, `2–100` characters after trimming.
  - `email`: required, valid email format, at most `254` characters.
  - `bio` / `synopsis`: required, nonblank, `5–1000` characters after trimming.
  - `tags`: required array, `0–10` tags, each nonblank and `1–40` characters after trimming.
  - `ownerId`: required for listing create/replace, positive integer (`@Positive`).
- **PATCH DTOs:** Track field presence via `@JsonSetter(nulls = Nulls.SET)` and validate with `@NoExplicitNulls`. Explicit `null` values are rejected with `400` (with field-level errors), omitted fields remain unchanged, `[]` clears `tags`, and `{}` is a valid no-op. Failed updates leave stored records unchanged.
- **Query & Path Parameters:** `id` and `ownerId` must be positive integers; `page` must be `>= 0`; `size` must be `1–100`; `tag` is required, nonblank, and `1–40` characters after trimming.
- **Pagination Response Shape:** `{ content, page, size, totalElements, totalPages, first, last }`. When `totalElements == 0` (including out-of-range requests), `totalPages` is `0` and both `first` and `last` are `true`. For out-of-range pages when matches exist, `content` is `[]` with accurate totals.
- **Database Queries:** `findDistinctByTag` uses explicit `COUNT(DISTINCT ...)` count queries for accurate distinct counts before pagination. `GET /api/listings/by-owner/{ownerId}` returns `404` if the owner does not exist.

## Error Handling

All errors return `edu.sst.filmfestivalsubmissionportal.dto.ErrorResponse`:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "name": "Name must be between 2 and 100 characters after trimming"
  }
}
```

- Custom exceptions under `edu.sst.filmfestivalsubmissionportal.exception`: `FilmmakerProfileNotFoundException` (`404`), `FilmEntryNotFoundException` (`404`), `DuplicateFilmmakerProfileEmailException` (`409`), and `InvalidRequestException` (`400`).
- `GlobalExceptionHandler` (`@RestControllerAdvice`) handles all custom exceptions, `MethodArgumentNotValidException` (`400`), `ConstraintViolationException` / `HandlerMethodValidationException` (`400`), malformed JSON / type mismatch / missing required parameter (`400`), framework HTTP errors (`404`, `405`, `406`, `415`), and `catchAll` (`500` with `"Internal server error"` and `{}` while logging the cause server-side).
- Duplicate profile email conflicts are checked case-insensitively and translated from database `DataIntegrityViolationException` to `DuplicateFilmmakerProfileEmailException` (`409`).

## Verification Results

- **Clean build & automated tests (`mvn clean package` with JDK 25):** `BUILD SUCCESS` (`30` main source files, `4` test classes).
  - Tests run: `27`, Failures: `0`, Errors: `0`, Skipped: `0`
  - Covered: valid CRUD, trimmed boundary lengths, empty `tags: []`, invalid POST/PUT/PATCH, nested `tags[i]` errors, PATCH explicit `null` rejection / `{}` no-op / `[]` clearing tags, non-mutation on failed updates, invalid ID/paging/tag params, all 5 paginated routes (empty + out-of-range + `id ASC` sorting), nonexistent owner `404`, duplicate email & `DataIntegrityViolationException` → `409`, malformed JSON `400`, `405`, `415`, unknown route `404`, and simulated `catchAll` safe `500`.
- **Live PostgreSQL + Newman run (`npx --yes newman run postman_collection.json --color off`):**
  - Iterations: `1` executed, `0` failed
  - Requests: `26` executed, `0` failed
  - Test scripts: `26` executed, `0` failed
  - Assertions: `29` executed, `0` failed
  - Verified against a fresh temporary PostgreSQL database (dropped after the run), including empty initial pagination (`totalPages: 0`, `first: true`, `last: true`), `DISTINCT` tag search with `documentary`/`DOCUMENTARY`, out-of-range paging totals, PATCH presence semantics, `404` missing owner, `409` duplicate email, `400` malformed/invalid inputs, `405`, and `415`.

## Postman Collection

Import [`postman_collection.json`](postman_collection.json) into Postman or run it with `npx newman run postman_collection.json` against a clean database.
