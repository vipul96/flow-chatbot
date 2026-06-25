# Flow Chatbot API Documentation

Base URL (local): `http://localhost:8080`

Content-Type: `application/json`

OpenAPI spec: [`openapi.yaml`](openapi.yaml)

**Swagger UI:** http://localhost:8080/swagger-ui.html  
**OpenAPI JSON:** http://localhost:8080/api-docs

Architecture: [HLD.md](HLD.md) | [LLD.md](LLD.md)

---

## Overview

The Flow Chatbot API exposes a single REST endpoint for conversational interactions. The backend:

- Manages **sessions in Redis** (30-minute TTL)
- Stores **flow definitions, intents, and chat logs in MySQL**
- Supports **English (`en`), Hindi (`hi`), and Tamil (`ta`)**
- Detects **user intent** from natural language and routes to the correct flow

Web UI: `GET http://localhost:8080/` (static chat interface)

---

## Endpoints

### Send chat message

Creates a new session (if `sessionId` is omitted) or continues an existing one.

```
POST /api/chat/message
```

#### Request body

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `sessionId` | string | No | Existing session UUID. Omit on first message to start a new session. |
| `message` | string | Yes | User input (greeting, menu selection, free text, OTP, mobile, etc.) |
| `language` | string | No | Force language: `en`, `hi`, or `ta`. If omitted, language is auto-detected. |

#### Request example — start conversation

```bash
curl -X POST http://localhost:8080/api/chat/message \
  -H "Content-Type: application/json" \
  -d '{"message": "Hi"}'
```

#### Request example — intent (English)

```bash
curl -X POST http://localhost:8080/api/chat/message \
  -H "Content-Type: application/json" \
  -d '{"message": "I want to download my policy document"}'
```

#### Request example — intent (Hindi)

```bash
curl -X POST http://localhost:8080/api/chat/message \
  -H "Content-Type: application/json" \
  -d '{"message": "मुझे अपनी पॉलिसी डाउनलोड करनी है", "language": "hi"}'
```

#### Success response `200 OK`

| Field | Type | Description |
|-------|------|-------------|
| `sessionId` | string | Session ID for follow-up requests |
| `flowCode` | string | Current flow code |
| `nodeCode` | string | Current step in the flow |
| `message` | string | Bot message to display |
| `options` | array | Menu options (`id`, `label`) when applicable |
| `expectsInput` | boolean | Whether bot awaits user input |
| `completed` | boolean | Whether conversation has ended |
| `detectedIntent` | string | Matched intent code (if any) |
| `intentAcknowledgement` | string | Localized intent acknowledgement |
| `language` | string | Active language: `en`, `hi`, `ta` |

#### Response example

```json
{
  "sessionId": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "flowCode": "POLICY_DOCUMENT",
  "nodeCode": "SEARCH_METHOD",
  "message": "Sure, I can help you download your policy document.\n\nHow would you like to search?\n1. Policy Number\n2. Mobile Number",
  "options": [
    { "id": "POLICY_NO", "label": "Policy Number" },
    { "id": "MOBILE", "label": "Mobile Number" }
  ],
  "expectsInput": true,
  "completed": false,
  "detectedIntent": "POLICY_DOCUMENT",
  "intentAcknowledgement": "Sure, I can help you download your policy document.",
  "language": "en"
}
```

#### Error `400 Bad Request`

```json
{ "error": "Session not found or expired" }
```

#### Error `500 Internal Server Error`

```json
{ "error": "Error message" }
```

---

## Supported inputs

| Type | Examples |
|------|----------|
| Greeting | `Hi`, `नमस्ते`, `வணக்கம்` |
| Menu | `1`, `2`, option label |
| Intent | `download my policy`, `पॉलिसी डाउनलोड` |
| Mobile | `9876543210` |
| OTP | `123456` (demo) |
| Policy no | `POL123456` |
| DOB | `15-06-1990` |
| Yes/No | `yes`, `हाँ`, `ஆம்`, `no`, `नहीं`, `இல்லை` |

---

## Flows & intents

| Flow | Description |
|------|-------------|
| `MAIN_MENU` | Root menu |
| `REQUEST_DOCUMENTS` | Document type selection |
| `POLICY_DOCUMENT` | Policy download (mobile / policy number) |

| Intent | Routes to |
|--------|-----------|
| `POLICY_DOCUMENT` | Policy download flow |
| `REQUEST_DOCUMENTS` | Document menu |
| `ID_CARD` | ID card request |
| `CERT_80D` | 80D certificate |
| `LOCATE_US` | Branch info |
| `CLAIM` | Claim info |
| `TELECONSULT` | Teleconsultation info |

---

## Session & config

| Item | Value |
|------|-------|
| Session store | Redis (`chat:session:{id}`) |
| Session TTL | 30 minutes |
| MySQL DB | `flow_chatbot` |
| MySQL user | `chatbot` / `chatbot` |
| Redis | `localhost:6379` |

MySQL setup script: [`../mysql/flow_chatbot.sql`](../mysql/flow_chatbot.sql)

Demo policy numbers & test scenarios: [`DEMO_DATA.md`](DEMO_DATA.md)

---

## Docker

```bash
docker compose up --build
```

API + UI: http://localhost:8080
