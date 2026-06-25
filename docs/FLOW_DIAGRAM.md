# Flow Diagram — All Scenarios (Dummy Data)

Complete decision-tree coverage for the Flow Chatbot, with **demo values** on every path.  
See also [DEMO_DATA.md](./DEMO_DATA.md) and [flow-diagram.puml](./flow-diagram.puml) (PlantUML).

**Demo OTP (all flows):** `123456`

---

## 1. System overview

```mermaid
flowchart TB
    subgraph Entry["Entry layer"]
        U[User message] --> LD{Language detect}
        LD --> IM{Intent match?}
        IM -->|Yes| IT[Jump to flow/node]
        IM -->|No + MAIN_WELCOME or DOC_TYPE_MENU| FB{Known menu/greeting?}
        FB -->|No| MAIN[Fallback → MAIN_WELCOME]
        FB -->|Yes| MN[Process menu/input]
        IM -->|No + other node| IN[Validate at current node]
    end

    subgraph Flows["Flows (MySQL-driven)"]
        MAIN --> MM[MAIN_MENU]
        IT --> MM
        IT --> RD[REQUEST_DOCUMENTS]
        IT --> PD[POLICY_DOCUMENT]
        MN --> MM
        MN --> RD
        MN --> PD
        RD --> PD
        MM --> WU[SESSION_WRAP_UP]
        RD --> WU
        PD --> WU
    end

    WU -->|Continue Yes| MM
    WU -->|Continue No + Rating| SE[SESSION_END]
```

---

## 2. MAIN_MENU

```mermaid
flowchart LR
    MW[MAIN_WELCOME] -->|Request Documents| SRD[SWITCH_REQUEST_DOCS]
    MW -->|Locate Us| LU[LOCATE_US_MSG]
    MW -->|Claim| CL[CLAIM_MSG]
    MW -->|Teleconsultation| TC[TELECONSULT_MSG]

    SRD --> RD[REQUEST_DOCUMENTS / DOC_TYPE_MENU]
    LU --> ME[MAIN_END]
    CL --> ME
    TC --> ME
    ME --> WU[SESSION_WRAP_UP]
```

| Path | How to trigger | Dummy input |
|------|----------------|-------------|
| Request Documents | Menu option 1 or intent `request document` | — |
| Locate Us | Menu option 2 or intent `locate us` | — |
| Claim | Menu option 3 or intent `file claim` | — |
| Teleconsultation | Menu option 4 or intent `teleconsult` | — |
| Unknown intent | Any unmatched text on welcome | e.g. `renew my policy` → fallback to menu |

---

## 3. REQUEST_DOCUMENTS

```mermaid
flowchart LR
    DM[DOC_TYPE_MENU] -->|Policy Document| SP[SWITCH_POLICY]
    DM -->|ID Card| IC[ID_CARD_MSG]
    DM -->|80D Certificate| C8[CERT_80D_MSG]

    SP --> PD[POLICY_DOCUMENT]
    IC --> RE[REQ_DOCS_END]
    C8 --> RE
    RE --> WU[SESSION_WRAP_UP]
```

| Path | Trigger | Result |
|------|---------|--------|
| Policy Document | Menu or intent `download my policy` | → Policy flow |
| ID Card | Menu or intent `id card` | Team will contact |
| 80D Certificate | Menu or intent `80d certificate` | Email within 48h |

---

## 4. POLICY_DOCUMENT — Mobile path

```mermaid
flowchart TB
    SM[SEARCH_METHOD] -->|Mobile Number| EM[ENTER_MOBILE]
    EM --> CR[CONFIRM_REGISTERED]

    CR -->|Yes| FP[FETCH_POLICIES]
    CR -->|No| ERM[ENTER_REGISTERED_MOBILE]
    ERM --> SO[SEND_OTP]
    SO --> EO[ENTER_OTP]
    EO --> VO[VALIDATE_OTP]
    VO -->|success| BO{OTP valid?}
    VO -->|fail| IO[INVALID_OTP]
    BO -->|Yes| FP
    BO -->|No| IO
    IO --> EIO[END_INVALID_OTP]

    FP --> SP[SELECT_POLICY]
    SP --> RD[RETURN_DOC_MOBILE]
    RD --> EM2[END_MOBILE]
    EM2 --> WU[SESSION_WRAP_UP]
```

### Scenario A — Registered mobile (no OTP)

| Step | User input | System |
|------|------------|--------|
| 1 | `download my policy` | Intent → SEARCH_METHOD |
| 2 | `Mobile Number` | ENTER_MOBILE |
| 3 | `9876543210` | CONFIRM_REGISTERED |
| 4 | `Yes` | FETCH_POLICIES |
| 5 | `1` or `12345671287` | SELECT_POLICY → document |
| 6 | — | END_MOBILE → wrap-up |

**Policies shown:** `12345671287` (Super Star), `124125612512` (Health Assure)

### Scenario B — Different chat mobile (OTP required)

| Step | User input | System |
|------|------------|--------|
| 1 | `download policy` | SEARCH_METHOD |
| 2 | `Mobile Number` | ENTER_MOBILE |
| 3 | `9999888877` | CONFIRM_REGISTERED |
| 4 | `No` | ENTER_REGISTERED_MOBILE |
| 5 | `9123456780` | SEND_OTP |
| 6 | `123456` | FETCH_POLICIES |
| 7 | `2` or `124125612513` | SELECT_POLICY → document |

**Policies shown:** `12345671288` (Super Star), `124125612513` (Health Assure)

### Scenario E1 — Invalid OTP (mobile path)

| Step | User input | System |
|------|------------|--------|
| … | `9123456780` after No | SEND_OTP |
| OTP | `000000` | INVALID_OTP → **END_INVALID_OTP** (session ends) |

---

## 5. POLICY_DOCUMENT — Policy number + DOB path

```mermaid
flowchart TB
    SM[SEARCH_METHOD] -->|Policy Number| EP[ENTER_POLICY]
    EP --> ED[ENTER_DOB]
    ED --> VP[VALIDATE_POLICY]
    VP --> BP{policyValid?}
    BP -->|Yes| RDP[RETURN_DOC_POLICY]
    BP -->|No| PI[POLICY_INVALID]
    PI --> EPI[END_POLICY_INVALID]

    RDP --> CW[CONFIRM_WHATSAPP]
    CW -->|Yes| SOW[SEND_OTP_WA]
    CW -->|No| ENW[END_NO_WHATSAPP]
    SOW --> EOW[ENTER_OTP_WA]
    EOW --> VOW[VALIDATE_OTP_WA]
    VOW --> BOW{OTP valid?}
    BOW -->|Yes| SW[SHARE_WHATSAPP]
    BOW -->|No| IO[INVALID_OTP → END_INVALID_OTP]
    SW --> EW[END_WHATSAPP]
    ENW --> WU[SESSION_WRAP_UP]
    EW --> WU
```

### Scenario C — Policy + DOB (download only)

| Step | User input | Notes |
|------|------------|-------|
| 1 | `download my policy` | — |
| 2 | `Policy Number` | — |
| 3 | `12345671287` | Super Star (Rajesh) |
| 4 | `15-06-1985` | Must match insured DOB |
| 5 | `No` (WhatsApp) | END_NO_WHATSAPP |

**Alternate valid pairs:**

| Policy | Product | DOB |
|--------|---------|-----|
| `124125612512` | Health Assure | `15-06-1985` |
| `12345671288` | Super Star | `22-03-1990` |
| `124125612513` | Health Assure | `22-03-1990` |

### Scenario D — Policy + DOB + WhatsApp

| Step | User input | Notes |
|------|------------|-------|
| 1–4 | Same as Scenario C | Valid policy + DOB |
| 5 | `Yes` | SEND_OTP_WA |
| 6 | `123456` | SHARE_WHATSAPP → END_WHATSAPP |

### Scenario E3 — Invalid policy / DOB

| Step | User input | Result |
|------|------------|--------|
| Policy | `99999999999` | — |
| DOB | `01-01-2000` | POLICY_INVALID → **END_POLICY_INVALID** |

---

## 6. SESSION_WRAP_UP (after every flow completion)

```mermaid
flowchart LR
    CP[CONTINUE_PROMPT] -->|Yes| CTM[CONTINUE_TO_MAIN]
    CP -->|No| RP[RATING_PROMPT 1–5]
    CTM --> MW[MAIN_WELCOME]
    RP --> SE[SESSION_END]
```

| Path | User input | Next |
|------|------------|------|
| Continue | `Yes` | Back to main menu (new task) |
| End session | `No` | Rating menu |
| Rating | `1` … `5` | SESSION_END (analytics + feedback saved) |

**Example:** Complete policy download → `No` → `5 - Excellent` → thank you message.

---

## 7. Intent shortcuts (natural language)

Intents skip menus when matched on **MAIN_WELCOME** or **DOC_TYPE_MENU**.

```mermaid
flowchart LR
    subgraph Intents
        I1[download my policy] --> PD[POLICY_DOCUMENT / SEARCH_METHOD]
        I2[request document] --> RD[REQUEST_DOCUMENTS / DOC_TYPE_MENU]
        I3[id card] --> IC[ID_CARD_MSG]
        I4[80d certificate] --> C8[CERT_80D_MSG]
        I5[locate us] --> LU[LOCATE_US_MSG]
        I6[file claim] --> CL[CLAIM_MSG]
        I7[teleconsult] --> TC[TELECONSULT_MSG]
    end
```

Multilingual examples: `पॉलिसी डाउनलोड`, `பாலிசி பதிவிறக்க` → same targets as English.

---

## 8. Full scenario checklist

| ID | Scenario | Key dummy data | End node |
|----|----------|----------------|----------|
| **S1** | Mobile + registered Yes | `9876543210`, Yes, policy `12345671287` | END_MOBILE |
| **S2** | Mobile + OTP path | `9999888877`, No, `9123456780`, OTP `123456` | END_MOBILE |
| **S3** | Policy + DOB download | `12345671287`, `15-06-1985`, WhatsApp No | END_NO_WHATSAPP |
| **S4** | Policy + DOB + WhatsApp | `12345671287`, `15-06-1985`, Yes, OTP `123456` | END_WHATSAPP |
| **S5** | ID Card request | intent `id card` | REQ_DOCS_END |
| **S6** | 80D certificate | intent `80d` | REQ_DOCS_END |
| **S7** | Locate / Claim / Teleconsult | menu or intent | MAIN_END |
| **S8** | Wrap-up continue | Yes after any END | MAIN_WELCOME |
| **S9** | Wrap-up + rating | No → rating `5` | SESSION_END |
| **E1** | Bad OTP (mobile) | OTP `000000` | END_INVALID_OTP |
| **E2** | Bad OTP (WhatsApp) | OTP `000000` | END_INVALID_OTP |
| **E3** | Bad policy/DOB | `99999999999` | END_POLICY_INVALID |
| **E4** | Unknown intent | `renew my policy` on welcome | MAIN_WELCOME (fallback) |
| **E5** | Invalid menu | `99` at menu | retry message |
| **E6** | Decline WhatsApp | No at CONFIRM_WHATSAPP | END_NO_WHATSAPP |

---

## 9. Render PlantUML

```bash
# VS Code / IntelliJ: open docs/flow-diagram.puml
# Or CLI:
plantuml docs/flow-diagram.puml
```

Generates PNG/SVG with the same paths and dummy-data legend.

---

## 10. Node type legend

| Type | Behaviour |
|------|-----------|
| MENU | Show options; user picks by label or number |
| INPUT | Validate mobile, OTP, policy, date |
| CONFIRM | Yes / No (multilingual) |
| ACTION | PolicyService / NotificationService |
| BRANCH | Route on `otpValid` / `policyValid` |
| MESSAGE | Auto-advance info message |
| END | Complete flow → SESSION_WRAP_UP |
| SWITCH_FLOW | Jump to another flow definition |
