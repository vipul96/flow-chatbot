# Demo Data — Policy & Mobile Numbers

Use these dummy values when testing the chatbot locally.

**Demo OTP (all scenarios):** `123456`

---

## Policy numbers

| Policy Number | Product | Insured | Mobile | DOB |
|---------------|---------|---------|--------|-----|
| `12345671287` | **Super Star** | Rajesh Kumar | `9876543210` | `15-06-1985` |
| `124125612512` | **Health Assure** | Rajesh Kumar | `9876543210` | `15-06-1985` |
| `12345671288` | **Super Star** | Priya Sharma | `9123456780` | `22-03-1990` |
| `124125612513` | **Health Assure** | Priya Sharma | `9123456780` | `22-03-1990` |

---

## Scenario 1 — Same mobile (registered number)

Customer is chatting from their own registered mobile and confirms **Yes** when asked.

| Field | Value |
|-------|-------|
| Mobile | `9876543210` |
| Registered? | **Yes** |

**Policies returned:**

| # | Policy Number | Product |
|---|---------------|---------|
| 1 | `12345671287` | Super Star |
| 2 | `124125612512` | Health Assure |

### Test steps

```
1. "download my policy"
2. Choose Mobile Number
3. Enter: 9876543210
4. Confirm registered mobile: yes
5. Select policy 1 or 2
6. Download document
```

---

## Scenario 2 — Different registered mobile (other insured)

Customer enters a mobile that is **not** their registered number, then provides the **actual** registered mobile and completes OTP.

| Step | Mobile entered | Action |
|------|----------------|--------|
| 1 | `9999888877` (any non-registered) | Enter chatting mobile |
| 2 | Confirm registered? | **No** |
| 3 | `9123456780` | Enter registered mobile of insured |
| 4 | OTP | `123456` |

**Policies returned (Priya Sharma — Spouse):**

| # | Policy Number | Product |
|---|---------------|---------|
| 1 | `12345671288` | Super Star |
| 2 | `124125612513` | Health Assure |

### Test steps

```
1. "download policy"
2. Choose Mobile Number
3. Enter: 9999888877
4. Registered mobile? no
5. Enter registered mobile: 9123456780
6. OTP: 123456
7. Select policy
```

---

## Scenario 3 — Policy number + DOB (direct lookup)

| Policy Number | Product | DOB |
|---------------|---------|-----|
| `12345671287` | Super Star | `15-06-1985` |
| `124125612512` | Health Assure | `15-06-1985` |
| `12345671288` | Super Star | `22-03-1990` |
| `124125612513` | Health Assure | `22-03-1990` |

### Test steps

```
1. "download policy"
2. Choose Policy Number
3. Enter: 12345671287
4. Enter DOB: 15-06-1985
5. Optional: Share on WhatsApp → OTP 123456
```

---

## Architecture

| Service | Responsibility |
|---------|----------------|
| `PolicyService` | Lookup policies by mobile, validate policy+DOB, document URL |
| `NotificationService` | Send OTP, validate OTP, WhatsApp/email sharing |

Flow action handlers delegate to these services (thin adapters).
