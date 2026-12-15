# RupeeCopilot — Incremental Learning & Build Roadmap

> **How to use this roadmap:**
> Don't rush through multiple phases in one sitting. Complete **one milestone at a time**, test its endpoints in Postman/cURL, inspect the generated tables in Supabase, and make sure you understand *why* each Spring Boot annotation or pattern is used before moving to the next box.

---

## Stage 0: Foundation & Developer Experience (Completed)
- [x] Initialize Spring Boot 4.2.0 project (`com.roshan798.rupee_copilot`) with Java 21/22 & Maven.
- [x] Connect to Supabase PostgreSQL via Session Pooler (`aws-0-ap-southeast-2.pooler.supabase.com:5432`).
- [x] Set up package structure (`config`, `controller`, `dto`, `entity`, `exception`, `repository`, `security`, `service/impl`, `rag`, `mcp`, `aspect`).
- [x] Verify health endpoint (`/api/v1/test`) and enable `spring-boot-devtools` hot-reload.

---

## Stage 1: Global Exception Handling & API Standards (Warm-up)
*Goal: Before writing business logic, establish a clean way to return errors so every future API fails gracefully.*

- [x] **Create Custom Exceptions** in `exception/`:
  - [x] `ResourceNotFoundException` (maps to HTTP `404`).
  - [x] `DuplicateResourceException` (maps to HTTP `409`).
  - [x] `UnauthorizedAccessException` (maps to HTTP `403`).
- [x] **Build `GlobalExceptionHandler`** (`@RestControllerAdvice`):
  - [x] Handle validation errors (`MethodArgumentNotValidException`) and return RFC 7807 `ProblemDetail` responses.
  - [x] Handle your custom exceptions cleanly without leaking stack traces.
- [x] **Learning Checkpoint:**
  - *Understand how `@RestControllerAdvice` intercepts exceptions across all controllers and how `ProblemDetail` standardizes JSON error payloads.*

---

## Stage 2: Authentication & User Identity (Start Here for Features)
*Goal: Build user registration, login, and stateless JWT security so every financial record belongs to an authenticated user.*

### 2A. User Entity & Persistence
- [x] **Create `UserAccount` Entity** in `entity/`:
  - [x] Fields: `id` (UUID or Long), `fullName`, `email` (unique, indexed), `passwordHash`, `currency` (default `"INR"`), `role` (`ROLE_USER`), `createdAt`, `updatedAt`.
  - [x] Use `@CreationTimestamp` and `@UpdateTimestamp` for automatic auditing.
- [x] **Create `UserAccountRepository`** extending `JpaRepository<UserAccount, UUID>`:
  - [x] Add `Optional<UserAccount> findByEmail(String email)` and `boolean existsByEmail(String email)`.
- [x] **Verify in Supabase:** Run the app and confirm the `user_accounts` table is created automatically via Hibernate `ddl-auto: update`.

### 2B. Spring Security & JWT Setup
- [x] **Add Dependencies** to `pom.xml`:
  - [x] `spring-boot-starter-security`
  - [x] `jjwt-api`, `jjwt-impl`, `jjwt-jackson` (for signing/verifying JWTs).
- [x] **Create `JwtService`** in `security/`:
  - [x] Generate access tokens containing `userId` and `email`.
  - [x] Validate token signature and expiration.
- [x] **Create `JwtAuthenticationFilter`** (`OncePerRequestFilter`):
  - [x] Extract `Bearer <token>` from the `Authorization` header and populate `SecurityContextHolder`.
- [x] **Create `SecurityConfig`** in `config/`:
  - [x] Configure `BCryptPasswordEncoder`.
  - [x] Disable CSRF (stateless REST API), set session policy to `STATELESS`.
  - [x] Permit `/api/v1/auth/**` and `/api/v1/test`; require authentication for everything else.

### 2C. Auth DTOs, Service & Controller
- [ ] **Create Java `record` DTOs** in `dto/auth/`:
  - [ ] `RegisterRequest(String fullName, String email, String password)` with `@NotBlank`, `@Email`, `@Size(min = 8)`.
  - [ ] `LoginRequest(String email, String password)`.
  - [ ] `AuthResponse(String accessToken, String email, String fullName)`.
- [ ] **Implement `AuthService` & `AuthController`** (`/api/v1/auth/register`, `/api/v1/auth/login`, `/api/v1/users/me`).
- [ ] **Learning Checkpoint:**
  - *Trace the full request lifecycle: Filter → SecurityContext → Controller → Service → BCrypt → Repository. Test protected `/api/v1/users/me` with and without a JWT.*

---

## Stage 3: Categories & Expense Tracking (Core Domain)
*Goal: Let an authenticated user organize spending categories and log daily transactions using `BigDecimal` for financial accuracy.*

### 3A. Category Management
- [ ] **Create `Category` Entity**:
  - [ ] Fields: `id`, `name` (e.g., *Food, Rent, Transport, Investments, Shopping*), `type` (`EXPENSE` or `INCOME`), `isSystemDefault` (boolean), and `@ManyToOne(fetch = FetchType.LAZY) UserAccount user` (nullable for global defaults).
- [ ] **Seed Default Categories**:
  - [ ] Use a `CommandLineRunner` (or `ApplicationRunner`) in `config/` to insert standard Indian personal-finance categories if the table is empty.
- [ ] **Build `CategoryController` & `CategoryService`**:
  - [ ] `GET /api/v1/categories` (returns system defaults + user's custom categories).
  - [ ] `POST /api/v1/categories` (create a custom category).

### 3B. Expense & Income Ledger
- [ ] **Create `Expense` Entity**:
  - [ ] Fields: `id`, `amount` (`BigDecimal` with `precision = 12, scale = 2` — *never use `double` for money*), `description`, `merchant`, `paymentMethod` (`UPI`, `CARD`, `CASH`, `NET_BANKING`), `transactionDate` (`LocalDate`), `createdAt`.
  - [ ] Relationships: `@ManyToOne(fetch = FetchType.LAZY) UserAccount user` and `@ManyToOne(fetch = FetchType.LAZY) Category category`.
- [ ] **Create `ExpenseRepository`**:
  - [ ] Custom JPQL / derived queries: find by `userId` and `transactionDate` between start/end dates, filter by `categoryId`, and sum total spending per category.
- [ ] **Build `ExpenseService` & `ExpenseController`**:
  - [ ] `POST /api/v1/expenses` (log a transaction).
  - [ ] `GET /api/v1/expenses` (support pagination `Pageable`, month/year filter, and category filter).
  - [ ] `PUT /api/v1/expenses/{id}` & `DELETE /api/v1/expenses/{id}` (verify ownership before modifying!).
- [ ] **Learning Checkpoint:**
  - *Understand why `FetchType.LAZY` prevents N+1 queries, why `BigDecimal` avoids floating-point rounding bugs, and how Spring Data `Pageable` works.*

---

## Stage 4: Monthly Budgets & Financial Analytics
*Goal: Add spending limits, alerts, and summary dashboards—plus caching for fast read performance.*

- [ ] **Create `MonthlyBudget` Entity**:
  - [ ] Fields: `id`, `month` (`int` 1–12), `year` (`int`), `limitAmount` (`BigDecimal`), `user` (`@ManyToOne`), `category` (`@ManyToOne`, nullable if overall monthly budget).
  - [ ] Add a database unique constraint on `(user_id, category_id, month, year)`.
- [ ] **Implement `BudgetService` & `BudgetController`**:
  - [ ] `POST /api/v1/budgets` (set or update a monthly limit).
  - [ ] `GET /api/v1/budgets/status?month=12&year=2026` (returns limit, actual spent, remaining balance, percentage used, and status: `SAFE`, `WARNING` > 80%, or `EXCEEDED` > 100%).
- [ ] **Build Dashboard Summary Endpoint**:
  - [ ] `GET /api/v1/analytics/summary?month=12&year=2026` returning total spent, category-wise breakdown, top merchants, and month-over-month comparison.
- [ ] **Add Caffeine Caching**:
  - [ ] Add `spring-boot-starter-cache` and `com.github.ben-manes.caffeine:caffeine`.
  - [ ] Cache dashboard summaries (`@Cacheable`) and evict (`@CacheEvict`) whenever an expense is added, updated, or deleted.
- [ ] **Learning Checkpoint:**
  - *Learn cache-aside pattern (`@Cacheable` / `@CacheEvict`) and writing JPQL aggregate projections (`SUM`, `GROUP BY`) directly into Java records.*

---

## Stage 5: Audit Logging & AOP (Cross-Cutting Concerns)
*Goal: Automatically record sensitive actions (login, budget changes, expense deletions) without cluttering business services.*

- [ ] **Create `ActivityAuditLog` Entity**:
  - [ ] Fields: `id`, `userId`, `action` (e.g., `EXPENSE_DELETED`), `entityType`, `entityId`, `details`, `timestamp`.
- [ ] **Create Custom Annotation `@Auditable(action = "...")`** in `aspect/`.
- [ ] **Implement `AuditAspect` (`@Aspect`, `@Component`)**:
  - [ ] Intercept methods annotated with `@Auditable` after successful execution and save an `ActivityAuditLog` entry asynchronously (`@Async`).
- [ ] **Learning Checkpoint:**
  - *Understand Aspect-Oriented Programming (AOP), JoinPoints, and how Spring proxies intercept method calls.*

---

## Stage 6: AI Financial Copilot — RAG & Natural Language Queries (Spring AI)
*Goal: Turn RupeeCopilot from a CRUD tracker into an intelligent financial assistant using Spring AI + pgvector.*

- [ ] **Enable `pgvector` in Supabase**:
  - [ ] Run `CREATE EXTENSION IF NOT EXISTS vector;` in the Supabase SQL Editor.
- [ ] **Add Spring AI Dependencies** to `pom.xml`:
  - [ ] `spring-ai-bom` (`2.1.0`), `spring-ai-starter-model-ollama` (or OpenAI/Groq), and `spring-ai-starter-vector-store-pgvector`.
- [ ] **Embed Expense & Policy Context (`rag/`)**:
  - [ ] Whenever an expense or budget is created/updated, generate a concise text summary document (with `userId` in metadata) and upsert it into `VectorStore`.
- [ ] **Build AI Copilot Chat Endpoint (`POST /api/v1/copilot/ask`)**:
  - [ ] Use Spring AI `ChatClient` with `QuestionAnswerAdvisor` (filtered strictly by `userId` metadata so users never see another user's financial data!).
  - [ ] Register Java `@Tool` methods (e.g., `getMonthlySpendingByCategory`, `getRemainingBudget`) so the LLM can call live SQL queries for exact math instead of guessing numbers.
- [ ] **Learning Checkpoint:**
  - *Understand Retrieval-Augmented Generation (RAG), vector embeddings, metadata filtering for multi-tenant security, and LLM Tool/Function Calling.*

---

## Stage 7: MCP Server Exposure & Production Polish
*Goal: Expose RupeeCopilot tools via Model Context Protocol (MCP) and prepare the app for deployment.*

- [ ] **Add Spring AI MCP Server Starter**:
  - [ ] Expose your financial query tools (`getBudgetStatus`, `searchExpenses`, `addExpense`) over MCP so external AI clients (Claude Desktop, VS Code, etc.) can interact with RupeeCopilot.
- [ ] **Write Integration Tests**:
  - [ ] Test critical flows (Auth + Expense creation + Budget calculation) with `@SpringBootTest` and `MockMvc`.
- [ ] **Externalize Secrets & Containerize**:
  - [ ] Move Supabase credentials and JWT secret keys to environment variables (`${DB_URL}`, `${DB_PASSWORD}`, `${JWT_SECRET}`).
  - [ ] Add a multi-stage `Dockerfile` for cloud deployment.

## Security & Error Handling
- [ ] **Unify Spring Security Filter Errors with `ApiResponse<T>`**
  - **Issue:** Exceptions thrown inside `JwtAuthFilter` (expired/malformed/missing JWT) and Spring Security's `AuthenticationEntryPoint` (`401`) / `AccessDeniedHandler` (`403`) execute before `@RestControllerAdvice` (`GlobalExceptionHandler`), so they currently bypass the global `ApiResponse<T>` envelope.
  - **Planned Fix:**
    1. Inject `HandlerExceptionResolver` (`@Qualifier("handlerExceptionResolver")`) into `JwtAuthFilter` and delegate caught JWT/auth exceptions via `resolver.resolveException(request, response, null, ex)` so `GlobalExceptionHandler` formats them into `ApiResponse.fail(...)`.
    2. Configure custom `AuthenticationEntryPoint` and `AccessDeniedHandler` beans in `SecurityConfig` to either delegate to `HandlerExceptionResolver` or serialize `ApiResponse.fail(...)` directly with `ObjectMapper` (`application/json`).