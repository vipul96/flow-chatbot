# High-Level Design (HLD) — Flow Chatbot

## 1. Purpose

A **decision-tree insurance chatbot** that guides customers through structured flows (documents, claims, teleconsultation) with:

- Natural language **intent detection** (en / hi / ta)
- **Session-based** multi-turn conversations
- **Configurable flows** stored in MySQL
- **Pluggable business services** (policy, notifications)

---

## 2. System context

```mermaid
flowchart TB
    User[Customer / Web UI]
    API[Spring Boot REST API]
    Engine[Flow Engine]
    Intent[Intent Matcher]
    Policy[Policy Service]
    Notify[Notification Service]
    Redis[(Redis Sessions)]
    MySQL[(MySQL Flows + Logs)]

    User -->|POST /api/chat/message| API
    API --> Engine
    Engine --> Intent
    Engine --> Policy
    Engine --> Notify
    Engine --> Redis
    Engine --> MySQL
    Intent --> MySQL
```

---

## 3. Major components

| Component | Responsibility |
|-----------|----------------|
| **ChatController** | REST entry point |
| **FlowEngine** | State machine orchestration per message |
| **FlowRegistry** | Loads flow definitions from MySQL (cached) |
| **IntentMatcherService** | Keyword/phrase intent routing |
| **SessionService** | Redis session CRUD + TTL |
| **PolicyService** | Dummy policy lookup, validation, document URL |
| **NotificationService** | OTP, WhatsApp, email (demo) |
| **FeedbackService** | Stores session rating in MySQL logs |
| **ChatLogService** | Inbound/outbound audit trail |

---

## 4. Conversation lifecycle

```mermaid
stateDiagram-v2
    [*] --> MainMenu: New session / Hi
    MainMenu --> SubFlow: Menu or Intent
    SubFlow --> SubFlow: Inputs / OTP / Actions
    SubFlow --> FlowComplete: END node
    FlowComplete --> ContinuePrompt: Auto wrap-up
    ContinuePrompt --> MainMenu: User says Yes
    ContinuePrompt --> Rating: User says No
    Rating --> SessionEnd: 1-5 rating
    SessionEnd --> [*]
    MainMenu --> MainMenu: Unknown intent fallback
```

---

## 5. Flow catalogue

| Flow code | Purpose |
|-----------|---------|
| `MAIN_MENU` | Root services menu |
| `REQUEST_DOCUMENTS` | Document type selection |
| `POLICY_DOCUMENT` | Policy download (mobile / policy no) |
| `SESSION_WRAP_UP` | Continue? → Rating → End |

---

## 6. Intent handling

| Scenario | Behaviour |
|----------|-----------|
| Known intent phrase | Route directly to target flow/node |
| Unknown phrase on main / doc menu | **Fallback to main menu** with help message |
| Valid menu option | Normal transition |
| Greeting (Hi / नमस्ते / வணக்கம்) | Show menu without error |

---

## 7. Post-conversation wrap-up

When any sub-flow reaches an **END** node (except final `SESSION_END`):

1. Show completion message from that flow
2. Ask: **"Would you like to continue with something else?"**
3. **Yes** → return to `MAIN_MENU`
4. **No** → rating (1–5) → thank you → **session completed**

---

## 8. Deployment (Docker)

```mermaid
flowchart LR
    subgraph docker_compose
        App[flow-chatbot-app :8080]
        MySQL[(mysql :3306)]
        Redis[(redis :6379)]
    end
    App --> MySQL
    App --> Redis
```

| Service | Port |
|---------|------|
| App + Swagger UI | 8080 |
| MySQL | 3306 |
| Redis | 6379 |

**Swagger UI:** http://localhost:8080/swagger-ui.html

---

## 9. Non-functional

| Concern | Approach |
|---------|----------|
| Session TTL | 30 min (Redis) |
| i18n | en, hi, ta (DB + detector) |
| Extensibility | New flows/intents via MySQL inserts |
| SoC | Handlers → PolicyService / NotificationService |

---

## 10. Related documents

- [LLD.md](LLD.md) — data model, Redis/MySQL detail, class diagram
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md) — REST usage
- [openapi.yaml](openapi.yaml) / Swagger UI — OpenAPI spec
- [DEMO_DATA.md](DEMO_DATA.md) — test policy numbers
