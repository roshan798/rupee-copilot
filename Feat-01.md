# Rupee Copilot: Multi-Agent, Memory & Human-in-the-Loop (HITL) Roadmap

**Status:** Planned  
**Target Stack:** Spring Boot 4.2 · Spring AI 2.1 · PostgreSQL (Supabase + pgvector) · Groq (`groqChatClient`) · Gemini (`geminiChatClient`) · React/Next.js  
**Package:** `com.roshan798.rupee_copilot`

---

## 1. Architecture Overview

### Request Flow Diagram

```text
POST /api/v1/copilot/ask  { conversationId, question }
        │
        ▼
┌─────────────────────────────────────────┐
│  1. CopilotRouterAgent (groqChatClient) │  Fast & low-cost intent classifier
│     (receives recent memory context!)   │
│     Structured Output:                  │
│     GENERAL | ANALYTICS | ACTION        │
└───────┬───────────────┬──────────────┬──┘
        │               │              │
        ▼               ▼              ▼
┌──────────────┐ ┌──────────────────┐ ┌────────────────────────────────┐
│ General      │ │ Finance Analyst  │ │ Transaction Draft Agent        │
│ Agent (Groq) │ │ Agent (Gemini)   │ │ (Gemini, NO direct DB writes!) │
│              │ │                  │ │                                │
│ - Memory only│ │ - Memory         │ │ - Memory                       │
│ - No RAG     │ │ - RAG (pgvector  │ │ - Read-only listCategories()   │
│ - No SQL tool│ │   + userId filt) │ │ - Structured DraftTransaction  │
│ - Greetings, │ │ - SQL @Tools     │ │ - Saves PENDING action in DB   │
│   follow-ups,│ │ - User's own     │ │                                │
│   general Qs │ │   data & math    │ │                                │
└──────────────┘ └──────────────────┘ └───────────────┬────────────────┘
                                                      │
                                                      ▼
                                         Returns Confirmation Card JSON
                                         to Frontend ([Confirm] / [Cancel])
                                                      │
                                                      ▼
                        POST /api/v1/copilot/actions/{actionId}/confirm
                                                      │
                                                      ▼
                                         1. Validate userId + PENDING + expiry
                                         2. Mark status = CONFIRMED (atomic)
                                         3. Call ExpenseService / IncomeService
                                         4. Auto-fires RagSyncEvent → pgvector
```

### Design Principles
- **Multi-Model Routing:** Groq handles fast routing and general conversation (~150–250 ms); Gemini handles user-specific RAG/SQL analytics and structured transaction extraction.
- **Memory-Aware Routing:** The router inspects the last few messages too, so a bare follow-up like `"150"` right after `"Add a coffee expense"` still routes to `ACTION`, and `"Summarize what you just said"` routes to `GENERAL`.
- **No Direct LLM Writes:** The AI can only *propose* a draft (`pending_copilot_actions`). Actual ledger writes happen exclusively via explicit human confirmation on `/actions/{actionId}/confirm`.
- **Tenant Isolation Everywhere:** `userId` is extracted strictly from `SecurityContextHolder` (never from request bodies or LLM tool parameters) and propagated to:
  1. Chat memory key (`{userId}:{conversationId}`)
  2. `QuestionAnswerAdvisor` metadata filter (`userId == '{userId}'`)
  3. `ToolContext` inside every `@Tool` method
  4. Ownership check on `/actions/{actionId}/confirm` and `/cancel`
- **Event Pipeline Reuse:** Confirming a draft invokes the existing `ExpenseService` / `IncomeService`, which automatically publishes `RagSyncEvent` so `pgvector` stays updated.

---

## 2. Database Schema Changes

### 2.1 Conversation Memory Table (`copilot_chat_memory`)
```sql
CREATE TABLE copilot_chat_memory (
    id BIGSERIAL PRIMARY KEY,
    conversation_key VARCHAR(128) NOT NULL, -- format: "{userId}:{conversationId}"
    role VARCHAR(20) NOT NULL,              -- USER | ASSISTANT | SYSTEM
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_chat_memory_key_time
    ON copilot_chat_memory (conversation_key, created_at DESC);
```

### 2.2 Pending Actions Table (`pending_copilot_actions`)
```sql
CREATE TABLE pending_copilot_actions (
    id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL,
    conversation_id VARCHAR(64) NOT NULL,
    action_type VARCHAR(20) NOT NULL,       -- ADD_EXPENSE | ADD_INCOME
    payload JSONB NOT NULL,                 -- {amount, categoryId, categoryName, date, description}
    status VARCHAR(20) NOT NULL,            -- PENDING | CONFIRMED | CANCELLED | EXPIRED
    expires_at TIMESTAMPTZ NOT NULL,        -- default: now() + 15 minutes
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_pending_actions_user_status
    ON pending_copilot_actions (user_id, status, expires_at);
```

---

## 3. Implementation Checklist

### Phase 1: Database Entities & Repositories
- [ ] Create `CopilotChatMessage` JPA entity mapped to `copilot_chat_memory`
- [ ] Create `CopilotChatMessageRepo` with query to fetch the latest `N` messages by `conversationKey` ordered by `createdAt`
- [ ] Create `PendingCopilotAction` JPA entity mapped to `pending_copilot_actions` (with `ActionType` and `ActionStatus` enums)
- [ ] Create `PendingCopilotActionRepo` with `findByIdAndUserId(UUID id, Long userId)`
- [ ] Run schema migration (or temporarily set `DDL_AUTO=update` in `.env` and switch back to `none` after tables are created)

### Phase 2: PostgreSQL-Backed Chat Memory
- [ ] Implement `PostgresChatMemory` implementing Spring AI's `ChatMemory` interface
  - Enforce sliding window (e.g., last 10–15 messages per `conversationKey`)
  - Format key strictly as `userId + ":" + conversationId`
- [ ] Wire `MessageChatMemoryAdvisor` using `PostgresChatMemory`
- [ ] Expose `GET /api/v1/copilot/conversations/{conversationId}/messages` so the UI restores chat history on reload

### Phase 3: Multi-Agent Routing & Specialized Agents
- [ ] Create DTOs/records:
  - `CopilotIntent` enum (`GENERAL`, `ANALYTICS`, `ACTION`)
  - `RouteDecision(CopilotIntent intent, String reason)`
  - `DraftTransaction(String type, BigDecimal amount, Long categoryId, String categoryName, LocalDate date, String description, String missingField)`
  - Update `CopilotAskRequest(String conversationId, String question)`
  - Update `CopilotAskResponse(String conversationId, CopilotIntent intent, String answer, PendingActionDto pendingAction)`
- [ ] Implement `CopilotRouterAgent`
  - Uses `groqChatClient` with `.entity(RouteDecision.class)` + last 3–5 messages from memory
  - Classification rules:
    - `GENERAL`: greetings, small talk, follow-ups answerable purely from recent chat memory, general finance concepts (e.g., 50/30/20 rule, SIPs, budgeting tips), or questions about what Rupee Copilot can do
    - `ANALYTICS`: questions about the user's *own* expenses, income, budgets, spending totals, trends, categories, or saved notes
    - `ACTION`: requests to add, record, log, or create a new expense or income (including short replies completing a previous incomplete draft)
  - Falls back to `ANALYTICS` if structured output parsing fails
- [ ] Implement `GeneralAgent`
  - Uses `groqChatClient` + `MessageChatMemoryAdvisor` only (no RAG, no SQL tools)
- [ ] Refactor existing RAG + SQL logic into `AnalyticsAgent`
  - Uses `geminiChatClient` + `MessageChatMemoryAdvisor` + `QuestionAnswerAdvisor` (order `HIGHEST_PRECEDENCE + 100`, strict `userId` filter) + `FinanceCopilotTools` + `toolContext(Map.of("userId", userId))`
- [ ] Implement `TransactionDraftAgent`
  - Uses `geminiChatClient` + `MessageChatMemoryAdvisor` + read-only `listCategories()` `@Tool` (scoped via `ToolContext`)
  - Outputs structured `DraftTransaction`
  - If `missingField != null` (e.g., missing amount or unclear category), return a clarifying question without creating a `PENDING` row
  - If complete, save a `PendingCopilotAction` (`status = PENDING`, `expires_at = now() + 15m`) and return the confirmation payload

### Phase 4: Human-in-the-Loop (HITL) Endpoints
- [ ] Add `POST /api/v1/copilot/actions/{actionId}/confirm`
  - Verify `action.userId == authenticatedUserId`
  - Verify `status == PENDING` and `expiresAt.isAfter(Instant.now())`
  - Perform atomic `PENDING -> CONFIRMED` status update (prevents duplicate writes from double-clicks)
  - Call existing `ExpenseService.createExpense(...)` or `IncomeService.createIncome(...)`
  - Return saved transaction summary + confirmation message
- [ ] Add `POST /api/v1/copilot/actions/{actionId}/cancel`
  - Verify ownership + `status == PENDING`
  - Update `status = CANCELLED`
- [ ] (Optional) Add a `@Scheduled` cleanup job to mark expired `PENDING` rows as `EXPIRED`

### Phase 5: Frontend UI Integration
- [ ] Generate and persist a `conversationId` per chat session (`crypto.randomUUID()`)
- [ ] Send `{ conversationId, question }` to `POST /api/v1/copilot/ask` with `credentials: 'include'`
- [ ] Render message history loaded from `GET /api/v1/copilot/conversations/{conversationId}/messages` on mount
- [ ] Render an interactive **Confirmation Card** when `response.pendingAction` is present:
  - Display Type (`EXPENSE` / `INCOME`), Amount (`₹`), Category, Date, Description
  - **[Confirm]** button → calls `POST /api/v1/copilot/actions/{actionId}/confirm`, disables both buttons while submitting, shows success state
  - **[Cancel]** button → calls `POST /api/v1/copilot/actions/{actionId}/cancel`, shows cancelled state
- [ ] Handle `401` (session expired) and `409`/`410` (action already confirmed/cancelled/expired) cleanly

---

## 4. Verification Scenarios

1. **General Route (Greeting & Memory Follow-up):**
   - `"Hi, who are you?"` → routed to `GeneralAgent` (`intent: GENERAL`), fast Groq response, zero `pgvector` or SQL tool logs.
   - `"What is the 50/30/20 budgeting rule?"` → routed to `GeneralAgent` (`intent: GENERAL`), answered without hitting `pgvector` or SQL.
   - `"Summarize what you just told me in 1 line"` → routed to `GeneralAgent` (`intent: GENERAL`), answered purely from `PostgresChatMemory`.
2. **Analytics Route:** `"How much budget is left for December 2026?"` → routed to `AnalyticsAgent` (`intent: ANALYTICS`), `QuestionAnswerAdvisor` applies `userId` filter, `getRemainingBudget` runs live SQL.
3. **Incomplete Action + Memory:**
   - Turn 1: `"Add a coffee expense"` → `TransactionDraftAgent` asks for the amount (`pendingAction: null`).
   - Turn 2: `"150"` → router sees Turn 1 in memory, routes to `ACTION`, returns `pendingAction` with `amount: 150`.
4. **Full Action + HITL Confirm:**
   - `"Add ₹450 expense for Domino's pizza today under Food"` → returns `PENDING` card.
   - Click **Confirm** → expense saved in PostgreSQL, `RagSyncEvent` logged in `DEBUG`, vector row upserted in `public.vector_store`.
5. **Double-Click Safety:** Sending `/confirm` twice returns success once and `409 Conflict` on the second call without creating a duplicate expense.
6. **Tenant Isolation:** User B calling `/confirm` or `/messages` with User A's `actionId` or `conversationId` is rejected.

---

## 5. Later Enhancements (Post-MVP)
- Allow editing `amount`, `category`, or `date` directly inside the Confirmation Card before clicking Confirm.
- Add Transactional Outbox Pattern for guaranteed `pgvector` sync if the JVM crashes mid-`@Async`.
- Split read / embed / write phases in `RagSyncListener` so HikariCP connections are never held during Gemini HTTP embedding calls.