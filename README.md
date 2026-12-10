# Employee Management System

![CI](https://github.com/Jeffrey1806/employee-management-system/actions/workflows/ci.yml/badge.svg)

![App screenshot](docs/screenshot.png)

A full-stack employee management application built with **Java 17, Spring Boot and MySQL**. It has a REST API
with role-based security, a JPA/Hibernate data layer, validation and error handling, automated tests,
Docker support and a simple web UI.

## Features

- Create, view, update and delete employees (CRUD)
- Search across name, email, department and designation, with sorting and pagination
- Login with **HTTP Basic authentication** and BCrypt-hashed passwords
- Role-based access: **ADMIN** can change data, **USER** is read-only
- Input validation with field-level error messages (HTTP 400) and duplicate email detection (HTTP 409)
- Interactive API documentation (Swagger UI)
- Data stored in **MySQL**, so it survives restarts
- Unit tests (JUnit 5, Mockito), repository tests and API integration tests (MockMvc). Tests use an in-memory
  H2 database, so they run without MySQL
- Dockerfile, Docker Compose (app + MySQL) and a GitHub Actions CI pipeline

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.4 (Web, Data JPA, Security, Validation, Actuator) |
| Database | MySQL 8 (H2 for tests and an optional fallback profile) |
| API docs | springdoc-openapi (Swagger UI) |
| Frontend | HTML, CSS, vanilla JavaScript (served by Spring Boot) |
| Testing | JUnit 5, Mockito, Spring MockMvc, Spring Security Test |
| DevOps | Maven, Docker, Docker Compose, GitHub Actions |

## Project structure

```
src/main/java/com/jeffrey/ems/
├── EmployeeManagementApplication.java
├── config/        SecurityConfig, OpenApiConfig, DataLoader (demo data)
├── controller/    EmployeeController, AuthController
├── dto/           EmployeeRequest, EmployeeResponse, PageResponse, ApiError, MeResponse
├── exception/     ResourceNotFoundException, DuplicateEmailException, GlobalExceptionHandler
├── model/         Employee, AppUser, Role
├── repository/    EmployeeRepository, AppUserRepository
├── security/      AppUserDetailsService
└── service/       EmployeeService
src/main/resources/
├── application.properties        (MySQL settings, overridable by environment variables)
├── application-h2.properties     (optional in-memory fallback profile)
└── static/                       (index.html, app.js, style.css)
src/test/                         (service, repository and API tests; H2 config)
```

## Requirements

- JDK 17 or newer (`java -version`)
- Maven 3.9+ (`mvn -version`)
- MySQL 8 (installed locally, or run in Docker; see below)

## 1. Set up MySQL (choose one)

**Option A: Docker (easiest)**

```bash
docker run --name ems-mysql -e MYSQL_ROOT_PASSWORD=rootpass -e MYSQL_DATABASE=ems -p 3306:3306 -d mysql:8.4
```

Your password is then `rootpass`.

**Option B: MySQL installed on your computer**

Install MySQL Server 8 (MySQL Installer on Windows) and remember the `root` password you choose. The app
creates the `ems` database and its tables automatically on first start. If your MySQL user cannot create
databases, create it yourself first:

```sql
CREATE DATABASE ems;
```

## 2. Run the application

The app reads the database settings from environment variables (defaults: user `root`, empty password,
`localhost:3306`). Set your password in the **same terminal window** where you start the app.

Windows Command Prompt:
```
set DB_PASSWORD=rootpass
mvn spring-boot:run
```

Git Bash / Linux / macOS:
```bash
export DB_PASSWORD=rootpass
mvn spring-boot:run
```

PowerShell:
```powershell
$env:DB_PASSWORD="rootpass"
mvn spring-boot:run
```

Other variables you can set: `DB_USERNAME`, `DB_URL`, `PORT`.

Open **http://localhost:8080** and sign in:

| Username | Password | Access |
|---|---|---|
| `admin` | `admin123` | Full access (add, edit, delete) |
| `user` | `user123` | Read-only |

Other URLs: Swagger UI at http://localhost:8080/swagger-ui.html and the health check at
http://localhost:8080/actuator/health.

On the first start the app creates the tables, the two accounts and six sample employees. Later starts keep
your data.

### Check the data in MySQL

```bash
mysql -u root -p
```
```sql
USE ems;
SHOW TABLES;
SELECT id, first_name, last_name, email, department FROM employees;
SELECT username, role FROM app_users;
```

With the Docker option you can run the same commands with:
`docker exec -it ems-mysql mysql -uroot -prootpass ems`

### No MySQL available?

For a quick demo you can use the in-memory H2 profile (data is lost when the app stops):

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

## Run everything with Docker Compose

```bash
docker compose up --build
```

This starts MySQL and the app together, then open http://localhost:8080. MySQL is also reachable from your
computer on port 3307 (user `root`, password `rootpass`).

## Use the API with curl

```bash
# List employees (page 0, 5 per page, sorted by salary descending)
curl -u user:user123 "http://localhost:8080/api/employees?page=0&size=5&sortBy=salary&direction=desc"

# Search
curl -u user:user123 "http://localhost:8080/api/employees?q=engineering"

# Create (admin only)
curl -u admin:admin123 -X POST http://localhost:8080/api/employees \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Asha","lastName":"Rao","email":"asha@example.com","department":"Engineering","designation":"Developer","salary":700000,"joiningDate":"2024-01-15"}'

# Update (admin only)
curl -u admin:admin123 -X PUT http://localhost:8080/api/employees/1 \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Asha","lastName":"Rao","email":"asha@example.com","department":"Engineering","designation":"Senior Developer","salary":800000,"joiningDate":"2024-01-15"}'

# Delete (admin only)
curl -u admin:admin123 -X DELETE http://localhost:8080/api/employees/1
```

| Method | Endpoint | Role |
|---|---|---|
| GET | `/api/employees` (params: `q`, `page`, `size`, `sortBy`, `direction`) | USER, ADMIN |
| GET | `/api/employees/{id}` | USER, ADMIN |
| POST | `/api/employees` | ADMIN |
| PUT | `/api/employees/{id}` | ADMIN |
| DELETE | `/api/employees/{id}` | ADMIN |
| GET | `/api/me` | any signed-in user |

## Run the tests

```bash
mvn test
```

The tests use an in-memory H2 database, so MySQL does not need to be running. They cover business rules
(duplicate emails, missing records), the search query, authentication and authorization (401 / 403),
validation errors (400), conflicts (409), and full create/update/delete flows.

## Troubleshooting

| Problem | Fix |
|---|---|
| `Access denied for user 'root'` | `DB_PASSWORD` is missing or wrong. Set it in the same terminal window. |
| `Communications link failure` / connection refused | MySQL is not running or not on port 3306. Start it, or check `DB_URL`. |
| `Unknown database 'ems'` | Create it with `CREATE DATABASE ems;` or use a user allowed to create databases. |
| Port 8080 already in use | Run with `-Dspring-boot.run.arguments=--server.port=8081`. |

## Design notes

- **Layered architecture:** controller (HTTP) → service (business rules) → repository (database).
- **DTOs (Java records)** keep the API separate from the database entities.
- **Centralized error handling** with `@RestControllerAdvice` returns one consistent JSON error format.
- **Stateless Basic auth** keeps the API simple. For production, switch to JWT or OAuth2 and HTTPS.
- **Passwords** are stored only as BCrypt hashes. The demo passwords are set in `application.properties`
  and must be changed (or seeding disabled with `app.seed.enabled=false`) for any real deployment.
  Never commit your real database password; pass it through environment variables.
- **Schema** is managed by Hibernate (`ddl-auto=update`) for simplicity. A production system would use
  Flyway or Liquibase migrations.

## Possible improvements

JWT login, audit fields (created/updated by), department as its own table, CSV export, Flyway migrations,
rate limiting, and deployment to a cloud service.
