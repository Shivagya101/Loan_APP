# Loan_APP

A Spring Boot backend for user registration, loan applications, and automated/manual loan approval. The project was built incrementally across three phases starting from a single User service, evolving into a modular monolith with loan eligibility logic, and finally splitting into two independent microservices communicating over REST.

---

## Project Evolution (3 Phases)

### Phase 1 — User Management Service
- Set up a Spring Boot application connected to MySQL (via Docker Compose) with HikariCP connection pooling.
- Implemented User CRUD APIs (`POST`, `GET`, `PUT`, `DELETE`) with request/response DTOs and Jakarta Validation (`@Valid`).
- Added centralized exception handling (`@RestControllerAdvice`) returning consistent `ApiErrorResponse` payloads and request/service execution logging using Spring AOP (`@Aspect`, `@Around`).
- Added unit tests (JUnit 5 + Mockito) and integration tests (`@SpringBootTest`, `MockMvc`).

### Phase 2 — Modular Monolith & Loan Underwriting
- Organized User and Loan functionality into separate internal modules within a single application, keeping module boundaries clean (storing `userId` by reference without cross-module repository access).
- Implemented `LoanApprovalService` as a domain service for loan eligibility checks alongside `LoanApplicationService` for workflow and persistence.
- Added derived queries, JPQL filtering with `Pageable` pagination/sorting, a JPQL aggregation query (`SUM`) for total approved exposure, and manual review support for `PENDING_REVIEW` loans.

### Phase 3 — Microservices Architecture
- Extracted `user-service` (port `8081`) and `loan-application-service` (port `8080`) into two standalone Spring Boot applications.
- Provisioned separate MySQL databases (`user_db` and `loan_db`) with dedicated least-privilege database users (`user_svc` and `loan_svc`) via `docker/init-databases.sql`.
- Configured Spring Cloud OpenFeign (`UserServiceClient`, `FeignClientConfig`, `UserServiceErrorDecoder`) with per-client timeouts and error mapping (`404` / `503`) for service-to-service communication.

---

## Architecture Overview

```text
Client / Postman
   │
   ├──► user-service (port 8081) ──────────────────────► MySQL: user_db (user_svc)
   │         ▲
   │         │ OpenFeign (GET /api/users/{userId})
   │         │
   └──► loan-application-service (port 8080) ──────────► MySQL: loan_db (loan_svc)
```

---

## Tech Stack

- **Language & Runtime:** Java 21
- **Framework:** Spring Boot 4.2.0 (Web MVC, Data JPA, Validation, AOP / AspectJ)
- **Inter-Service Communication:** Spring Cloud OpenFeign (`2026.0.0`)
- **Database & Pooling:** MySQL 8.4 (Docker Compose), Hibernate ORM, HikariCP
- **Build Tool:** Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Testing:** JUnit 5, Mockito, Spring Boot Test (`@DataJpaTest`, `MockMvc`, `@MockitoBean`)

---

## Project Structure

```text
Loan_APP/
├── docker-compose.yml              # MySQL 8.4 container (host port 3307 -> 3306)
├── docker/
│   └── init-databases.sql          # Creates dev + test DBs (user_db, user_test_db, loan_db, loan_test_db) & users
├── postman/
│   └── Loan_APP.postman_collection.json
├── user-service/                   # Standalone microservice (Port 8081)
│   └── src/main/java/com/loanapp/
│       ├── aspect/                 # LoggingAspect
│       ├── controller/             # UserController
│       ├── dto/                    # CreateUserRequest, UpdateUserRequest, UserResponse, ApiErrorResponse
│       ├── entity/                 # User
│       ├── exception/              # UserNotFoundException, DuplicateEmailException, GlobalExceptionHandler
│       ├── repository/             # UserRepository
│       └── service/                # UserService
└── loan-application-service/       # Standalone microservice (Port 8080)
    └── src/main/java/com/loanapp/
        ├── aspect/                 # LoggingAspect
        ├── client/                 # UserServiceClient, UserClientResponse, FeignClientConfig, UserServiceErrorDecoder
        ├── controller/             # LoanApplicationController
        ├── dto/                    # ApplyLoanRequest, ReviewLoanRequest, LoanResponse, ApiErrorResponse
        ├── entity/                 # LoanApplication, LoanStatus
        ├── exception/              # LoanNotFoundException, UserNotFoundException, InvalidLoanStateException, DownstreamServiceException, GlobalExceptionHandler
        ├── repository/             # LoanApplicationRepository
        └── service/                # LoanApplicationService, LoanApprovalService
```

---

## Loan Eligibility Rules

When a user applies for a loan (`POST /api/loans`), `LoanApprovalService` evaluates the request in order:

1. **Credit score `< 650`** → `REJECTED`
2. **Estimated monthly EMI (`requestedAmount / tenureMonths`) `> 40%` of monthly income** → `REJECTED`
3. **Total exposure (`existingApprovedAmount + requestedAmount`) `> 24x` monthly income** → `REJECTED`
4. **Credit score `>= 750`** → `APPROVED`
5. **Credit score `650–749`** → `PENDING_REVIEW` *(can be manually approved or rejected via `PATCH /api/loans/{loanId}/decision`)*

---

## API Endpoints

### `user-service` (`http://localhost:8081`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/users` | Register a new user (`201`, `400`, `409`) |
| `GET` | `/api/users/{userId}` | Fetch a user by ID (`200`, `404`) |
| `GET` | `/api/users` | List all users (`200`) |
| `PUT` | `/api/users/{userId}` | Update an existing user (`200`, `400`, `404`, `409`) |
| `DELETE` | `/api/users/{userId}` | Delete a user (`204`, `404`) |

### `loan-application-service` (`http://localhost:8080`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/loans` | Apply for a loan; fetches user profile via OpenFeign (`201`, `400`, `404`, `503`) |
| `GET` | `/api/loans/{loanId}` | Fetch a loan application by ID (`200`, `404`) |
| `GET` | `/api/loans` | Paginated & sorted loan list (`?status=APPROVED&minAmount=100000&page=0&size=10`) |
| `GET` | `/api/loans/user/{userId}` | List all loans for a user (`200`, `404`, `503`) |
| `PATCH` | `/api/loans/{loanId}/decision` | Manually approve or reject a `PENDING_REVIEW` loan (`200`, `400`, `404`, `409`) |

---

## Getting Started

### Prerequisites
- Java 21
- Docker Desktop

### 1. Start MySQL
From the repository root:
```bash
docker compose up -d
```
This starts MySQL on `localhost:3307` and automatically runs `docker/init-databases.sql` to create `user_db`, `loan_db`, their isolated test databases (`user_test_db`, `loan_test_db`), and dedicated least-privilege users.

### 2. Run Both Microservices
Open two terminals:

**Terminal 1 — `user-service` (port 8081):**
```bash
cd user-service
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

**Terminal 2 — `loan-application-service` (port 8080):**
```bash
cd loan-application-service
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

### 3. Try the APIs in Postman
Import [postman/Loan_APP.postman_collection.json](postman/Loan_APP.postman_collection.json) into Postman. The collection includes pre-configured requests across three folders covering User CRUD, Loan applications/reviews/filtering, and downstream error handling (`404` and `503`).

---

## Running Tests

Make sure the Docker MySQL container is running (`docker compose up -d`), then run each service's test suite independently. Integration tests activate the Spring `test` profile (`src/test/resources/application-test.yml`) to run against isolated `user_test_db` and `loan_test_db` schemas with `@Transactional` rollback so they never interfere with dev/Postman data:

```bash
# user-service (17 tests: unit + MockMvc integration + context load)
cd user-service
./mvnw clean test             # Windows: .\mvnw.cmd clean test

# loan-application-service (31 tests: unit + @DataJpaTest repository + Feign ErrorDecoder + MockMvc integration + context load)
cd loan-application-service
./mvnw clean test             # Windows: .\mvnw.cmd clean test
```
