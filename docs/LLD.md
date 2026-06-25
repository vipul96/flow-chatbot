# Low-Level Design (LLD) — Flow Chatbot

## 1. Class diagram (core)

```mermaid
classDiagram
    class ChatController {
        +message(ChatRequest) ChatResponse
    }
    class FlowEngine {
        +handleMessage()
        -processInput()
        -autoAdvance()
        -returnToMainMenu()
        -switchToWrapUp()
    }
    class FlowRegistry {
        +getFlow()
        +getNode()
        +findTransition()
    }
    class SessionService {
        +createSession()
        +get()
        +save()
    }
    class IntentMatcherService {
        +match()
        +shouldFallbackToMainMenu()
    }
    class PolicyService {
        +findPoliciesByMobile()
        +validatePolicyAndDob()
        +getDocumentUrl()
    }
    class NotificationService {
        +sendOtp()
        +validateOtp()
        +sharePolicyOnWhatsApp()
    }
    class FlowActionHandler {
        <<interface>>
        +execute(context)
    }

    ChatController --> FlowEngine
    FlowEngine --> FlowRegistry
    FlowEngine --> SessionService
    FlowEngine --> IntentMatcherService
    FlowEngine --> FlowActionHandler
    FetchPoliciesByMobileHandler ..|> FlowActionHandler
    FetchPoliciesByMobileHandler --> PolicyService
    SendOtpHandler --> NotificationService
    ShareOnWhatsAppHandler --> NotificationService
```

---

## 2. MySQL — what we store

### 2.1 Schema overview

```mermaid
erDiagram
    flow_definition ||--o{ flow_node : contains
    flow_definition ||--o{ flow_transition : contains
    flow_definition {
        bigint id PK
        varchar code UK
        varchar name
        int version
        varchar root_node_code
        boolean is_active
    }
    flow_node {
        bigint id PK
        bigint flow_id FK
        varchar code
        varchar type
        text message_template
        json config
    }
    flow_transition {
        bigint id PK
        bigint flow_id FK
        varchar from_node_code
        varchar to_node_code
        varchar trigger_type
        varchar trigger_value
    }
    intent_definition {
        bigint id PK
        varchar code UK
        varchar name
        json patterns
        varchar target_flow_code
        varchar target_node_code
        text ack_message
        int priority
        boolean is_active
    }
    chat_message_log {
        bigint id PK
        varchar session_id
        varchar direction
        text content
        varchar node_code
        timestamp created_at
    }
```

### 2.2 Table purposes

| Table | Stored data | Read/write pattern |
|-------|-------------|-------------------|
| **flow_definition** | Flow metadata (code, version, root node) | Read at startup, cached in `FlowRegistry` |
| **flow_node** | Steps: menus, inputs, actions, messages, confirms | Read at startup |
| **flow_transition** | Edges between nodes (triggers) | Read at startup |
| **intent_definition** | Multilingual patterns → target flow | Read at startup |
| **chat_message_log** | Every inbound/outbound message + ratings | **Append-only** per turn |

### 2.3 What is NOT in MySQL

| Data | Why not |
|------|---------|
| Active session state | Ephemeral, fast access → **Redis** |
| OTP codes (demo) | In-memory in `NotificationService` |
| Policy master data (demo) | In-memory in `PolicyService` |

### 2.4 Node types (`flow_node.type`)

| Type | Role |
|------|------|
| `MENU` | Show numbered options |
| `INPUT` | Collect mobile, OTP, DOB, policy number |
| `CONFIRM` | Yes/No branch |
| `ACTION` | Call Java handler (fetch policy, send OTP) |
| `BRANCH` | Conditional routing (OTP valid, etc.) |
| `MESSAGE` | Info text, auto-advance |
| `SWITCH_FLOW` | Jump to another flow |
| `END` | Triggers wrap-up (or final session end) |

### 2.5 Trigger types (`flow_transition.trigger_type`)

`AUTO`, `OPTION`, `CONFIRM_YES`, `CONFIRM_NO`, `INPUT_VALID`, `ACTION_SUCCESS`, `ACTION_FAILURE`, `CONDITION_TRUE`, `CONDITION_FALSE`

### 2.6 Sample `flow_node.config` JSON

```json
{
  "options": [
    { "id": "MOBILE", "label": { "en": "Mobile Number", "hi": "...", "ta": "..." } }
  ],
  "inputType": "MOBILE",
  "contextKey": "mobileNumber",
  "actionKey": "FETCH_POLICIES_BY_MOBILE",
  "conditionKey": "otpValid",
  "switchFlowCode": "MAIN_MENU",
  "retryMessage": { "en": "Please select a valid option." }
}
```

### 2.7 Sample `intent_definition.patterns` JSON

```json
{
  "en": ["download policy", "policy document"],
  "hi": ["पॉलिसी डाउनलोड"],
  "ta": ["பாலிசி பதிவிறக்க"]
}
```

### 2.8 Rating storage

Ratings are logged in `chat_message_log`:

```
direction = INBOUND
content   = SESSION_RATING:5
node_code = RATING_PROMPT
```

---

## 3. Redis — what we store

### 3.1 Key format

```
chat:session:{sessionId}
```

Example: `chat:session:f47ac10b-58cc-4372-a567-0e02b2c3d479`

### 3.2 Value structure (JSON)

```json
{
  "sessionId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "flowCode": "POLICY_DOCUMENT",
  "flowVersion": 1,
  "currentNodeCode": "ENTER_OTP",
  "status": "ACTIVE",
  "context": {
    "language": "en",
    "mobileNumber": "9876543210",
    "confirmedMobile": "9876543210",
    "policies": ["12345671287", "124125612512"],
    "policyDisplayOptions": [
      "12345671287 - Rajesh Kumar (Super Star)",
      "124125612512 - Rajesh Kumar (Health Assure)"
    ],
    "mockOtp": "123456",
    "otpValid": true,
    "selectedPolicy": "12345671287",
    "documentUrl": "https://docs.example.com/policy/12345671287.pdf",
    "detectedIntent": "POLICY_DOCUMENT",
    "sessionRating": "5"
  }
}
```

### 3.3 Context keys reference

| Key | Set when | Used for |
|-----|----------|----------|
| `language` | Every turn | Localization |
| `mobileNumber` | Mobile input | Policy fetch, OTP |
| `confirmedMobile` | Registered mobile confirmed | Policy fetch |
| `policies` | After fetch | Policy selection list |
| `policyDisplayOptions` | After fetch | UI labels |
| `selectedPolicy` | User picks policy | Document generation |
| `policyNumber` / `insuredDob` | Policy-no path | Validation |
| `enteredOtp` | OTP input | Validation |
| `mockOtp` | Send OTP action | Demo validation |
| `documentUrl` | Return document | Download link |
| `sessionRating` | Rating menu | Feedback log |
| `completionMessage` | Flow END | Shown before continue prompt |

### 3.4 TTL

| Setting | Value |
|---------|-------|
| Property | `chatbot.session.ttl-minutes` |
| Default | **30 minutes** |
| Mechanism | Redis `SET` with expiration |

### 3.5 Redis vs MySQL

```mermaid
flowchart LR
    subgraph Redis["Redis (hot, ephemeral)"]
        S[Session state]
        C[Conversation context]
    end
    subgraph MySQL["MySQL (cold, durable)"]
        F[Flow definitions]
        I[Intent patterns]
        L[Message audit log]
    end
    Engine[FlowEngine] --> Redis
    Engine --> MySQL
```

---

## 4. Request processing sequence

```mermaid
sequenceDiagram
    participant U as User
    participant API as ChatController
    participant E as FlowEngine
    participant I as IntentMatcher
    participant R as Redis
    participant DB as MySQL

    U->>API: POST /api/chat/message
    API->>E: handleMessage()
    E->>R: load session
    E->>I: match intent (if eligible)
    alt intent matched
        E->>E: applyIntent → switch flow
    else unknown on main menu
        E->>E: returnToMainMenu()
    else normal input
        E->>E: processInput / validate
    end
    E->>E: autoAdvance (actions, branches)
  alt flow END reached
        E->>E: switchToWrapUp()
    end
    E->>R: save session
    E->>DB: log messages
    E-->>API: ChatResponse
    API-->>U: JSON response
```

---

## 5. Action handlers

| Action key | Service | Effect |
|------------|---------|--------|
| `FETCH_POLICIES_BY_MOBILE` | PolicyService | Populates `policies` in context |
| `VALIDATE_POLICY_DOB` | PolicyService | Sets `policyValid` |
| `RETURN_POLICY_DOCUMENT` | PolicyService | Sets `documentUrl` |
| `SEND_OTP` | NotificationService | Sets `mockOtp` |
| `VALIDATE_OTP` | NotificationService | Sets `otpValid` |
| `SHARE_ON_WHATSAPP` | NotificationService | Demo share |

---

## 6. API contract summary

See [openapi.yaml](openapi.yaml) and Swagger UI at `/swagger-ui.html`.

| Field | Description |
|-------|-------------|
| `sessionId` | Redis session reference |
| `flowCode` / `nodeCode` | Current position in state machine |
| `detectedIntent` | Matched intent code |
| `fallbackToMain` | `true` if unknown request redirected to main menu |
| `completed` | `true` only after rating + `SESSION_END` |

---

## 7. SQL scripts

| File | Purpose |
|------|---------|
| `mysql/flow_chatbot.sql` | Full setup + seed |
| `mysql/schema_only.sql` | Tables only |
| `src/main/resources/schema.sql` | Used by Spring on startup |
| `src/main/resources/data.sql` | Seed data on startup |

---

## 8. Extension points

1. **New flow** — insert into `flow_definition`, `flow_node`, `flow_transition`
2. **New intent** — insert into `intent_definition`, restart app
3. **New integration** — implement `FlowActionHandler`, register as Spring bean
4. **Real policy API** — replace `PolicyService` internals
5. **Real SMS/WhatsApp** — replace `NotificationService` internals
