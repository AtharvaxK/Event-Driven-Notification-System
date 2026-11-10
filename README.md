# 📬 Notification System — Event-Driven Email Notification Platform

A production-grade, event-driven notification microservice where clients submit notification requests via REST, and the system guarantees reliable delivery through a **Transactional Outbox Pattern** + **Kafka** pipeline — no message is ever lost even if the broker goes down.  
The architecture goes far beyond simple CRUD: it features **idempotency protection** at both the API and consumer level, a **scheduled outbox poller**, **Kafka retry + DLT**, per-attempt **delivery audit logging**, and **MailHog** for local email testing.

<p>
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white"/>
  <img src="https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white"/>
  <img src="https://img.shields.io/badge/Apache_Kafka-7.5-231F20?style=flat-square&logo=apachekafka&logoColor=white"/>
  <img src="https://img.shields.io/badge/PostgreSQL-15-4169E1?style=flat-square&logo=postgresql&logoColor=white"/>
  <img src="https://img.shields.io/badge/Redis-7-DC382D?style=flat-square&logo=redis&logoColor=white"/>
  <img src="https://img.shields.io/badge/MailHog-SMTP-F7A41D?style=flat-square&logo=maildotru&logoColor=white"/>
  <img src="https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker&logoColor=white"/>
</p>

---

## ✨ Features

- Submit notifications via REST with an optional `externalRequestId` for **idempotency** — duplicate requests return the original notification without creating a new one
- Template-based emails — `ORDER_CONFIRMATION`, `SIGNUP`, `PASSWORD_RESET`
- **Transactional Outbox Pattern** — `Notification` + `Outbox` row are written in a single DB transaction, so a Kafka publish failure can never cause a missed notification
- **Scheduled Outbox Poller** (`@Scheduled`, every 5 s) scans unpublished outbox rows and publishes them to the `email-notifications` Kafka topic (3 partitions)
- **Kafka Retry + Dead Letter Topic** — `@RetryableTopic` retries up to 3 times with exponential back-off (5 s, 10 s); exhausted messages land in the DLT and the notification status is updated to `DLT`
- **Two-layer consumer deduplication** — Redis cache (`processed:<id>`, 24 h TTL) is checked first; `ProcessedEvent` DB table is the durable fallback. Both layers together prevent double-delivery even after a broker restart
- **DeliveryLog** — every attempt (success or failure) is recorded: attempt number, SMTP status code, provider response, error message
- Full lifecycle tracking: `PENDING → QUEUED → SENT / FAILED / DLT`
- **MailHog** SMTP sink for local dev — inspect every outgoing email at `http://localhost:8025`
- One-command startup with **Docker Compose** (Postgres + Redis + ZooKeeper + Kafka + MailHog)

---

## 🏗️ Architecture

### Notification Flow

```
┌─────────────────────────────────────────────────────────┐
│  STEP 1 — API Layer                                     │
│                                                         │
│  POST /api/v1/notifications                             │
│    │                                                    │
│    ▼  NotificationService.sendNotification()            │
│    ① Check externalRequestId  →  duplicate? return early│
│    ② Save Notification  (status = PENDING)              │
│    ③ Serialize → save Outbox row  (@Transactional)      │
└──────────────────────────┬──────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────┐
│  STEP 2 — Outbox Poller  (@Scheduled every 5 s)         │
│                                                         │
│    ④ SELECT * FROM outbox WHERE published = false       │
│    ⑤ kafkaTemplate.send("email-notifications", payload) │
│    ⑥ outbox.published = true                            │
└──────────────────────────┬──────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────┐
│  STEP 3 — Kafka Consumer  (@RetryableTopic × 3)         │
│                                                         │
│    ⑦ Deserialize JSON → Notification                    │
│    ⑧ DeduplicationService.isProcessed()                 │
│       ├─ Redis check  (fast path, 24 h TTL)             │
│       └─ ProcessedEvent DB  (durable fallback)          │
│    ⑨ EmailService.sendEmail()  → JavaMailSender         │
│    ⑩ DeduplicationService.markProcessed()               │
│       ├─ Write Redis key                                │
│       └─ Save ProcessedEvent row                        │
│    ⑪ Update Notification status → SENT                  │
│    ⑫ Save DeliveryLog  (statusCode 250, provider resp.) │
└──────────────────────────┬──────────────────────────────┘
                           │ on failure → retry up to 3×
┌──────────────────────────▼──────────────────────────────┐
│  STEP 4 — Dead Letter Topic  (@DltHandler)              │
│                                                         │
│    ⑬ Save DeliveryLog  (statusCode 550, error msg)      │
│    ⑭ Update Notification status → DLT                   │
└─────────────────────────────────────────────────────────┘
```

### Architecture Diagram

```mermaid
flowchart LR
    Client["REST Client"]
    API["Spring Boot API\n:8080"]
    PG[("PostgreSQL")]
    Redis[("Redis\nDedup Cache")]
    Poller["OutBox Poller\n@Scheduled 5s"]
    Kafka{{"Kafka\nemail-notifications\n3 partitions"}}
    Consumer["EmailConsumer\n@RetryableTopic x3"]
    DLT{{"Dead Letter\nTopic"}}
    Mail["MailHog\n:1025  UI:8025"]

    Client -->|"POST /api/v1/notifications"| API
    API -->|"Notification + Outbox\n1 transaction"| PG
    Poller -->|"poll unpublished"| PG
    Poller -->|"publish JSON payload"| Kafka
    Kafka -->|"consume"| Consumer
    Consumer -->|"isProcessed?"| Redis
    Redis -.->|"fallback"| PG
    Consumer -->|"sendEmail"| Mail
    Consumer -->|"markProcessed\nDeliveryLog\nupdate status"| PG
    Consumer -->|"retries exhausted"| DLT
    DLT -->|"dltHandler\nstatus = DLT"| PG
```

---

## 🧰 Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.1, Spring Web MVC, Spring Data JPA (Hibernate), Lombok |
| Messaging | Apache Kafka 7.5, Spring Kafka (`@KafkaListener`, `@RetryableTopic`, `@DltHandler`) |
| Email | JavaMailSender, MailHog (local SMTP sink) |
| Database | PostgreSQL 15 |
| Cache | Redis 7 |

---

## 🗂️ Project Structure

```
notification-system/
├── docker-compose.yml
└── notification-system/
    ├── pom.xml
    └── src/main/java/com/atharva/notification_system/
        ├── NotificationSystemApplication.java
        │
        ├── Config/
        │   ├── KafkaTopicConfig.java      # NewTopic bean, String producer, byte[] producer for DLT retry
        │   └── RedisConfig.java           # RedisTemplate<String,String> bean
        │
        ├── Controller/
        │   └── NotificationController.java
        │       ├── POST   /api/v1/notifications                    → sendNotification()
        │       ├── GET    /api/v1/notifications/{id}               → sendNotificationDetails()
        │       └── GET    /api/v1/notifications/{id}/delivery-logs → sendDeliveryLogs()
        │
        ├── Service/
        │   ├── NotificationService.java       # sendNotification(), sendNotificationDetails()
        │   ├── OutBoxPublisherService.java    # publishNotifications() — @Scheduled poller
        │   ├── EmailService.java              # sendEmail() — wraps JavaMailSender
        │   ├── DeduplicationService.java      # isProcessed(), markProcessed() — Redis + DB
        │   └── DeliveryLogService.java        # sendDeliveryLogs() — maps DeliveryLog → DTO
        │
        ├── Consumer/
        │   └── EmailConsumer.java             # listen() + dltHandler()
        │
        ├── Entity/
        │   ├── Notification.java              # Root entity (status, attempts, lastError, timestamps)
        │   ├── Outbox.java                    # Outbox row (payload TEXT, published flag)
        │   ├── ProcessedEvent.java            # Consumer dedup — unique eventKey per notificationId
        │   └── DeliveryLog.java               # Per-attempt audit (statusCode, providerResponse, errorMessage)
        │
        ├── Repository/
        │   ├── NotificationRepository.java    # updateStatusAndSentAt, updateStatusAndFailedAt, updateStatus, incrementAttempts
        │   ├── OutboxRepository.java          # findAllByPublishedFalse()
        │   ├── ProcessedEventRepository.java  # existsByEventKey()
        │   └── DeliveryLogRepository.java     # findAllByNotificationId()
        │
        ├── DTO/
        │   ├── SendNotificationRequest.java   # userId, email, templateType, subject, variables, externalRequestId
        │   ├── SendNotificationResponse.java  # notificationId, status, message, acceptedAt
        │   ├── SendNotificationDetails.java   # id, externalRequestId, status, attempts, lastError, timestamps
        │   └── DeliveryLogsResponse.java      # attemptNo, status, statusCode, errorMessage, providerResponse, attemptedAt
        │
        ├── Enums/
        │   ├── Status.java        # PENDING, QUEUED, SENT, FAILED, DLT
        │   └── TemplateType.java  # ORDER_CONFIRMATION, SIGNUP, PASSWORD_RESET
        │
        └── Exceptions/
            ├── NotificationException.java     # Custom domain exception
            ├── SendMailException.java         # Thrown by EmailService on MailSendException
            └── GlobalExceptionHandler.java    # (to be completed as @RestControllerAdvice)
```

---

## 🗄️ Data Model

> **Notification** is the root. **Outbox** ensures at-least-once Kafka delivery. **ProcessedEvent** is the durable dedup record (Redis is the fast path). **DeliveryLog** is the full audit trail.

```mermaid
erDiagram
    NOTIFICATION {
        UUID id PK
        string userid
        string email
        string templateType
        string subject
        string variables
        string status
        int attempts
        string lastError
        string externalRequestId UK
        datetime createdAt
        datetime sentAt
        datetime failedAt
    }
    OUTBOX {
        UUID id PK
        UUID notification_id FK
        string eventType
        text payload
        boolean published
        datetime publishedAt
        datetime createdAt
    }
    PROCESSED_EVENT {
        UUID id PK
        UUID notification_id FK
        string eventKey UK
        datetime processedAt
    }
    DELIVERY_LOG {
        UUID id PK
        UUID notification_id FK
        int attemptNumber
        string status
        string providerResponse
        int statusCode
        string errorMessage
        datetime attemptedAt
    }

    NOTIFICATION ||--o{ OUTBOX : "has"
    NOTIFICATION ||--o{ PROCESSED_EVENT : "deduped by"
    NOTIFICATION ||--o{ DELIVERY_LOG : "audited by"
```

### Status Lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING : POST /api/v1/notifications
    PENDING --> QUEUED : Outbox poller publishes to Kafka
    QUEUED --> SENT : EmailConsumer sends successfully
    QUEUED --> FAILED : Send fails, retried by Kafka
    FAILED --> DLT : All retries exhausted
```

---

## 🚀 Getting Started

### Prerequisites
- Docker & Docker Compose
- JDK 21+

### 1. Clone

```bash
git clone https://github.com/AtharvaxK/Event-Driven-Notification-System.git
cd Event-Driven-Notification-System/notification-system
```

### 2. Start the infrastructure

```bash
docker compose up -d
```

| Service | Container | Port |
|---|---|---|
| PostgreSQL 15 | `notification-postgres` | `5432` |
| Redis 7 | `notification-redis` | `6379` |
| ZooKeeper | `notification-zookeeper` | `2181` |
| Kafka | `notification-kafka` | `9092` |
| MailHog | `notification-mailhog` | `1025` (SMTP) / `8025` (UI) |

### 3. Run the application

```bash
./mvnw spring-boot:run
```

Open **`http://localhost:8025`** to watch emails arrive in MailHog in real time.

---

## 📡 API Reference

All endpoints are prefixed with `/api/v1/notifications`.

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/` | Submit a notification request |
| `GET` | `/{notificationId}` | Get notification details and current status |
| `GET` | `/{notificationId}/delivery-logs` | Get full delivery attempt history |

### POST — Submit notification

**Request**
```json
{
  "userId": "user-abc-123",
  "email": "user@example.com",
  "templateType": "ORDER_CONFIRMATION",
  "subject": "Your order has been placed!",
  "variables": "{\"orderId\": \"ORD-9999\"}",
  "externalRequestId": "client-idempotency-uuid"
}
```

**Response `202 Accepted`**
```json
{
  "notificationId": "17ab286e-4da1-4aea-8960-a462e64fecce",
  "status": "PENDING",
  "message": "Notification queued for processing",
  "acceptedAt": "2026-10-11T16:45:00"
}
```

**Duplicate `externalRequestId` → same response, no duplicate created**
```json
{
  "notificationId": "17ab286e-4da1-4aea-8960-a462e64fecce",
  "status": "SENT",
  "message": "Notification Already Exist!",
  "acceptedAt": "2026-10-11T16:45:00"
}
```

### GET — Notification details

**Response `200 OK`**
```json
{
  "notificationId": "17ab286e-4da1-4aea-8960-a462e64fecce",
  "externalRequestId": "client-idempotency-uuid",
  "status": "SENT",
  "attempts": 1,
  "lastError": null,
  "createdAt": "2026-10-11T16:45:00",
  "sentAt": "2026-10-11T16:45:05",
  "failedAt": null
}
```

### GET — Delivery logs

**Response `200 OK`**
```json
[
  {
    "attemptNo": 1,
    "status": "SENT",
    "statusCode": 250,
    "providerResponse": "Email accepted by MailHog",
    "errorMessage": null,
    "attemptedAt": "2026-10-11T16:45:05"
  }
]
```

### Template Types

| Value | Description |
|---|---|
| `ORDER_CONFIRMATION` | Order placed confirmation |
| `SIGNUP` | Welcome / account created |
| `PASSWORD_RESET` | Password reset link |

---

## 🔁 Reliability Guarantees

| Guarantee | Mechanism |
|---|---|
| **No lost notifications** | Transactional Outbox — Notification + Outbox row in one DB transaction |
| **At-least-once Kafka delivery** | Outbox poller polls until `published = true` |
| **Idempotent API** | `externalRequestId` unique constraint — duplicate POST returns the existing record |
| **Idempotent consumer (fast path)** | Redis key `processed:<id>` with 24 h TTL, checked before any send attempt |
| **Idempotent consumer (durable)** | `ProcessedEvent.eventKey` unique DB constraint — survives Redis eviction or restarts |
| **Automatic retry** | `@RetryableTopic` — 3 attempts, 5 s / 10 s exponential back-off |
| **Dead Letter Topic** | After all retries, message goes to DLT, notification status updated to `DLT` |
| **Full audit trail** | `DeliveryLog` — every attempt recorded: attempt number, status code, provider response, error |

---

## 👤 Author

**Atharva Kansurkar** — [github.com/AtharvaxK](https://github.com/AtharvaxK)
