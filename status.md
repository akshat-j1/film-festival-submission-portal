# Project Status — Film Festival Submission Portal (Lab 02, Phase 1)

This document summarizes everything completed in **Phase 1 (Initial Setup)** of the **Film Festival Submission Portal** Spring Boot project, along with what has been verified and what remains for upcoming phases.

---

## 1. Workspace & Environment Inspection

- **Workspace directory:** `/Users/akshatjain/Documents/Film Festival Submission Portal` (initially empty; no existing project files).
- **Detected local environment:**
  - **JDK:** OpenJDK 25 (`25.0.1`, Temurin) at `/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home`
  - **Maven:** Apache Maven `3.10.0` in `~/.m2/wrapper/dists/apache-maven-3.10.0/dae9a06d`
  - **Spring Boot version cached:** `4.1.2`
  - **PostgreSQL:** `postgresql@17` installed locally via Homebrew, JDBC driver `42.7.14` cached in `~/.m2/repository`

---

## 2. Files Created

1. **`pom.xml`**
   - Parent POM: `org.springframework.boot:spring-boot-starter-parent:4.1.2`
   - Coordinates: `edu.sst:film-festival-submission-portal:0.0.1-SNAPSHOT`
   - Java version: `25`
   - Dependencies prepared:
     - `org.springframework.boot:spring-boot-starter-webmvc` (Spring Web MVC + embedded Tomcat)
     - `org.springframework.boot:spring-boot-starter-data-jpa` (Spring Data JPA + Hibernate)
     - `org.springframework.boot:spring-boot-starter-validation` (Jakarta Bean Validation)
     - `org.postgresql:postgresql` (`runtime` scope, PostgreSQL JDBC driver)
     - `org.springframework.boot:spring-boot-starter-webmvc-test` (`test` scope)
   - Build plugin: `org.springframework.boot:spring-boot-maven-plugin`

2. **`src/main/resources/application.properties`**
   - Configured `spring.application.name=Film Festival Submission Portal`
   - Added commented-out `TODO` placeholders for PostgreSQL datasource and Hibernate JPA settings to be enabled in the next phase.

3. **`src/main/java/edu/sst/filmfestivalsubmissionportal/FilmFestivalSubmissionPortalApplication.java`**
   - Main Spring Boot entry point annotated with `@SpringBootApplication`.

4. **`src/main/java/edu/sst/filmfestivalsubmissionportal/controller/FilmmakerProfileController.java`**
   - Annotated with `@RestController` and `@RequestMapping("/api/profiles")`.
   - Implemented temporary stub mappings for all six Filmmaker Profile endpoints returning `501 Not Implemented` (`ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build()`) with `TODO` comments for future service and DTO integration:
     - `POST /api/profiles` → `create(@RequestBody Map<String, Object> requestBody)`
     - `GET /api/profiles` → `findAll()`
     - `GET /api/profiles/{id}` → `findById(@PathVariable Long id)`
     - `PUT /api/profiles/{id}` → `replace(@PathVariable Long id, @RequestBody Map<String, Object> requestBody)`
     - `PATCH /api/profiles/{id}` → `patch(@PathVariable Long id, @RequestBody Map<String, Object> requestBody)`
     - `GET /api/profiles/search?tag=...` → `searchByTag(@RequestParam String tag)`

---

## 3. Package Structure Created

```text
src/
├── main/
│   ├── java/edu/sst/filmfestivalsubmissionportal/
│   │   ├── FilmFestivalSubmissionPortalApplication.java
│   │   ├── controller/
│   │   │   └── FilmmakerProfileController.java
│   │   ├── dto/         (empty, reserved for next phase)
│   │   ├── entity/      (empty, reserved for next phase)
│   │   ├── repository/  (empty, reserved for next phase)
│   │   └── service/     (empty, reserved for next phase)
│   └── resources/
│       └── application.properties
└── test/
    └── java/edu/sst/filmfestivalsubmissionportal/   (empty, reserved for tests)
```

---

## 4. Verification Results

- **`compile` (`mvn -o -Daether.syncContext.named.factory=rwlock-local compile`)**
  - Result: **`BUILD SUCCESS`** (compiled 2 source files with Java 25).
- **`test` (`mvn -o -Daether.syncContext.named.factory=rwlock-local test`)**
  - Result: **`BUILD SUCCESS`** (no test classes exist yet).
- **Application startup (`mvn -o -Daether.syncContext.named.factory=rwlock-local spring-boot:run`)**
  - Result: Spring Boot started, scanned JPA repositories (`Found 0 JPA repository interfaces`), initialized Tomcat on port `8080`, and then exited with:
    `Failed to configure a DataSource: 'url' attribute is not specified and no embedded datasource could be configured.`
  - Cause: Expected at this stage because `spring-boot-starter-data-jpa` is declared in `pom.xml`, while datasource configuration and database setup are deferred until the next phase.

---

## 5. Intentionally Left Unfinished (Next Phases)

- `FilmmakerProfile` and `FilmEntry` JPA entities and relationships
- `FilmmakerProfileRepository` and `FilmEntryRepository` interfaces
- Request/response DTO classes (`CreateRequest`, `ReplaceRequest`, `PatchRequest`, `Response`)
- Service classes (`FilmmakerProfileService`, `FilmEntryService`) and business logic
- `FilmEntryController` endpoints (`/api/listings`)
- PostgreSQL database setup and active `application.properties` datasource configuration
- Validation, error handling (`400`, `404`, `409`), tests, README/Postman documentation, and GitHub/submission steps
