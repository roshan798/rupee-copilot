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
- [x] **Create Java `record` DTOs** in `dto/auth/`:
  - [x] `RegisterRequest(String fullName, String email, String password)` with `@NotBlank`, `@Email`, `@Size(min = 8)`.
  - [x] `LoginRequest(String email, String password)`.
  - [x] `AuthResponse(String accessToken, String email, String fullName)`.
- [x] **Implement `AuthService` & `AuthController`** (`/api/v1/auth/register`, `/api/v1/auth/login`, `/api/v1/users/me`).
- [x] **Learning Checkpoint:**
  - *Trace the full request lifecycle: Filter → SecurityContext → Controller → Service → BCrypt → Repository. Test protected `/api/v1/users/me` with and without a JWT.*

---

## Stage 3: Categories & Expense Tracking (Core Domain)
*Goal: Let an authenticated user organize spending categories and log daily transactions using `BigDecimal` for financial accuracy.*

### 3A. Category Management
- [x] **Create `Category` Entity**:
  - [x] Fields: `id`, `name` (e.g., *Food, Rent, Transport, Investments, Shopping*), `type` (`EXPENSE` or `INCOME`), `isSystemDefault` (boolean), and `@ManyToOne(fetch = FetchType.LAZY) UserAccount user` (nullable for global defaults).
- [x] **Seed Default Categories**:
  - [x] Use a `CommandLineRunner` (or `ApplicationRunner`) in `config/` to insert standard Indian personal-finance categories if the table is empty.
- [x] **Build `CategoryController` & `CategoryService`**:
  - [x] `GET /api/v1/categories` (returns system defaults + user's custom categories).
  - [x] `POST /api/v1/categories` (create a custom category).

### 3B. Expense & Income Ledger
- [x] **Create `Expense` Entity**:
  - [x] Fields: `id`, `amount` (`BigDecimal` with `precision = 12, scale = 2` — *never use `double` for money*), `description`, `merchant`, `paymentMethod` (`UPI`, `CARD`, `CASH`, `NET_BANKING`), `transactionDate` (`LocalDate`), `createdAt`.
  - [x] Relationships: `@ManyToOne(fetch = FetchType.LAZY) UserAccount user` and `@ManyToOne(fetch = FetchType.LAZY) Category category`.
- [x] **Create `ExpenseRepository`**:
  - [x] Custom JPQL / derived queries: find by `userId` and `transactionDate` between start/end dates, filter by `categoryId`, and sum total spending per category.
- [x] **Build `ExpenseService` & `ExpenseController`**:
  - [x] `POST /api/v1/expenses` (log a transaction).
  - [x] `GET /api/v1/expenses` (support pagination `Pageable`, month/year filter, and category filter).
  - [x] `PUT /api/v1/expenses/{id}` & `DELETE /api/v1/expenses/{id}` (verify ownership before modifying!).
- [x] **Learning Checkpoint:**
  - *Understand why `FetchType.LAZY` prevents N+1 queries, why `BigDecimal` avoids floating-point rounding bugs, and how Spring Data `Pageable` works.*

---

## Stage 4: Monthly Budgets & Financial Analytics
*Goal: Add spending limits, alerts, and summary dashboards—plus caching for fast read performance.*

- [x] **Create `MonthlyBudget` Entity**:
  - [x] Fields: `id`, `month` (`int` 1–12), `year` (`int`), `limitAmount` (`BigDecimal`), `user` (`@ManyToOne`), `category` (`@ManyToOne`, nullable if overall monthly budget).
  - [x] Add a database unique constraint on `(user_id, category_id, month, year)`.
- [x] **Implement `BudgetService` & `BudgetController`**:
  - [x] `POST /api/v1/budgets` (set or update a monthly limit).
  - [x] `GET /api/v1/budgets/status?month=12&year=2026` (returns limit, actual spent, remaining balance, percentage used, and status: `SAFE`, `WARNING` > 80%, or `EXCEEDED` > 100%).
- [x] **Build Dashboard Summary Endpoint**:
  - [x] `GET /api/v1/analytics/summary?month=12&year=2026` returning total spent, category-wise breakdown, top merchants, and month-over-month comparison.
- [x] **Add Caffeine Caching**:
  - [x] Add `spring-boot-starter-cache` and `com.github.ben-manes.caffeine:caffeine`.
  - [x] Cache dashboard summaries (`@Cacheable`) and evict (`@CacheEvict`) whenever an expense is added, updated, or deleted.
- [x **Learning Checkpoint:**
  - *Learn cache-aside pattern (`@Cacheable` / `@CacheEvict`) and writing JPQL aggregate projections (`SUM`, `GROUP BY`) directly into Java records.*

---

## Stage 5: Audit Logging & AOP (Cross-Cutting Concerns)
*Goal: Automatically record sensitive actions (login, budget changes, expense deletions) without cluttering business services.*

- [x] **Create `ActivityAuditLog` Entity**:
  - [x] Fields: `id`, `userId`, `action` (e.g., `EXPENSE_DELETED`), `entityType`, `entityId`, `details`, `timestamp`.
- [x] **Create Custom Annotation `@Auditable(action = "...")`** in `aspect/`.
- [x] **Implement `AuditAspect` (`@Aspect`, `@Component`)**:
  - [x] Intercept methods annotated with `@Auditable` after successful execution and save an `ActivityAuditLog` entry asynchronously (`@Async`).
- [x] **Learning Checkpoint:**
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










## Stage 5.5: Scheduled & Batch Jobs (`@Scheduled`)
*Goal: Automate recurring finances, proactive alerts, DB housekeeping, and future RAG syncing.*

- [ ] **Enable Scheduling Infrastructure**
  - [ ] Add `@EnableScheduling` to `CacheConfig.java` (alongside `@EnableCaching` and `@EnableAsync`).
  - [ ] Create `scheduler/` package for periodic jobs.
  - [ ] *(Optional — Multi-instance safety)* Add ShedLock with a PostgreSQL lock table so duplicate jobs never run across multiple instances.

- [ ] **Recurring Transactions Engine** *(High Priority)*
  - [ ] Create `RecurringTransaction` entity & table (`amount`, `category_id`, `merchant`, `payment_method`, `frequency`, `next_run_date`, `active`, `user_id`).
  - [ ] Build CRUD endpoints (`POST/GET/PUT/DELETE /api/v1/recurring`).
  - [ ] Implement `RecurringTransactionScheduler` (`@Scheduled(cron = "0 5 0 * * *")`):
    - [ ] Query rows where `next_run_date <= today AND active = true`.
    - [ ] Insert generated entries into `expenses`.
    - [ ] Evict Caffeine `dashboardSummary` cache for affected users.
    - [ ] Advance `next_run_date` based on `frequency`.

- [ ] **Expired Token & Audit Log Cleanup** *(High Priority)*
  - [ ] Implement `MaintenanceScheduler` (`@Scheduled(cron = "0 0 3 * * *")`):
    - [ ] Bulk-delete expired/revoked refresh tokens.
    - [ ] Prune or archive `activity_audit_logs` older than 90/180 days.

- [ ] **Budget Alert & Anomaly Digest**
  - [ ] Add `notifications` table (or email integration) for proactive alerts.
  - [ ] Schedule daily/weekly job to flag `monthly_budgets` crossing `WARNING` (>80%) or `EXCEEDED` (>100%).
  - [ ] Detect spending spikes against the previous 30-day average and generate weekly digest summaries.

- [ ] **Monthly Financial Snapshot / Rollover Job**
  - [ ] Create `monthly_snapshots` table (`user_id`, `month`, `year`, `total_income`, `total_spent`, `savings_rate`, `top_category`, `top_merchant`).
  - [ ] Schedule job on the 1st of every month to persist the prior month's final summary.
  - [ ] *(Optional)* Auto-clone previous month's `monthly_budgets` into the new month.

- [ ] **Stage 6 Prep: Vector Embedding Sync Job**
  - [ ] Add `embedded` boolean flag (default `false`) to `expenses`.
  - [ ] Schedule background job to batch-embed un-synced expenses with `userId` metadata into `pgvector` and mark `embedded = true`.

## 6. LLM Observability & Tracing (Spring AI + OpenTelemetry)

Similar to LangSmith in Node.js LangChain, Spring AI emits built-in **Micrometer + OpenTelemetry** observations (`gen_ai.client.operation`, `spring.ai.advisor`, `spring.ai.tool`) covering prompts, token usage, latency, RAG retrieval, and `@Tool` execution.

### Options
- **Quick Local Debugging (`SimpleLoggerAdvisor`):** Zero external setup—logs prompts, advisor context, and model responses directly to the console during development.
- **Full Tracing UI — Langfuse (Recommended) / LangSmith:** Export Spring AI OpenTelemetry spans via **Arconia OpenTelemetry** (`arconia-opentelemetry-spring-boot-starter` + `arconia-opentelemetry-ai-semantic-conventions`) to visually inspect nested multi-agent traces (`CopilotRouterAgent` → `GeneralAgent` / `AnalyticsAgent` / `TransactionDraftAgent` → `@Tool` calls).

### Checklist
- [ ] Add `SimpleLoggerAdvisor` (dev profile only) for instant prompt/response inspection in logs
- [ ] Add Micrometer / OpenTelemetry + Arconia AI semantic conventions starter
- [ ] Configure OTLP exporter endpoint & auth headers via `.env` (Langfuse or LangSmith)
- [ ] Enable prompt/response capture **only in non-prod profiles** (privacy default: Spring AI omits financial prompt/tool payloads unless opted in)
- [ ] Verify a full multi-agent trace shows router classification, `QuestionAnswerAdvisor` timing, `@Tool` execution, and token counts (`input_tokens`, `output_tokens`, `total_tokens`)