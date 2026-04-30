# Part 4 — Notifications & Rewards API
### University Lost and Found Management System

This module is **Part 4** of the University Lost and Found Management System. It handles all notification delivery (in-app and email alerts) and the reward points ledger for users who help return lost items.

---

## Table of Contents
- [Overview](#overview)
- [Technologies Used](#technologies-used)
- [Project Structure](#project-structure)
- [Features](#features)
- [Database Schema](#database-schema)
- [API Endpoints](#api-endpoints)
- [Event System](#event-system)
- [Email Templates](#email-templates)
- [Setup & Running](#setup--running)
- [Testing](#testing)

---

## Overview

When a lost item is matched with a found item, this module:
1. Sends an **in-app notification** stored in the database
2. Sends an **email alert** to the item owner
3. **Credits reward points** to the user who submitted the found item
4. When the item is claimed, sends **confirmation notifications** and credits **bonus points** to the finder

---

## Technologies Used

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 3.2.5 | Application framework |
| Spring Data JPA | Database access layer |
| Spring Mail | Email sending |
| Spring Security | API authentication |
| Spring Events | Internal event queue |
| Hibernate | ORM / SQL generation |
| MySQL 8.0 | Relational database |
| Thymeleaf | HTML email templates |
| Lombok | Reduces boilerplate code |
| Maven | Build tool |
| Mailtrap | Email testing sandbox |

---

## Project Structure

```
notifications-rewards-api/
├── pom.xml                          ← Maven build configuration & dependencies
└── src/
    ├── main/
    │   ├── java/com/university/lostandfound/notifications/
    │   │   │
    │   │   ├── NotificationsRewardsApplication.java   ← Main entry point
    │   │   │
    │   │   ├── entity/                                ← Database table models
    │   │   │   ├── Notification.java                  ← In-app notification record
    │   │   │   ├── NotificationType.java              ← ITEM_MATCH, REWARD_EARNED, etc.
    │   │   │   ├── NotificationChannel.java           ← IN_APP, EMAIL, BOTH
    │   │   │   ├── RewardLedgerEntry.java             ← Single reward transaction
    │   │   │   └── RewardTransactionType.java         ← CREDIT or DEBIT
    │   │   │
    │   │   ├── repository/                            ← Database query interfaces
    │   │   │   ├── NotificationRepository.java        ← Queries for notifications
    │   │   │   └── RewardLedgerRepository.java        ← Queries + balance calculation
    │   │   │
    │   │   ├── dto/                                   ← Request & Response data shapes
    │   │   │   ├── SendNotificationRequest.java       ← Input: send a notification
    │   │   │   ├── NotificationResponse.java          ← Output: notification data
    │   │   │   ├── RewardTransactionRequest.java      ← Input: credit/debit points
    │   │   │   ├── RewardLedgerEntryResponse.java     ← Output: single transaction
    │   │   │   └── RewardBalanceResponse.java         ← Output: balance + history
    │   │   │
    │   │   ├── service/                               ← Business logic
    │   │   │   ├── NotificationService.java           ← Save notifications, send email
    │   │   │   └── RewardService.java                 ← Credit/debit points, get balance
    │   │   │
    │   │   ├── email/
    │   │   │   └── EmailService.java                  ← Sends HTML emails via SMTP
    │   │   │
    │   │   ├── event/                                 ← Internal event system (queue)
    │   │   │   ├── ItemMatchedEvent.java              ← Fired when lost = found match
    │   │   │   ├── FoundItemSubmittedEvent.java       ← Fired when someone submits found item
    │   │   │   ├── ItemClaimedEvent.java              ← Fired when owner claims item
    │   │   │   └── NotificationEventListener.java     ← Consumes all events → triggers alerts
    │   │   │
    │   │   ├── controller/                            ← REST API endpoints
    │   │   │   ├── NotificationController.java        ← /api/notifications
    │   │   │   ├── RewardController.java              ← /api/rewards
    │   │   │   └── EventController.java               ← /api/events (inter-module bridge)
    │   │   │
    │   │   └── config/
    │   │       ├── SecurityConfig.java                ← Stateless HTTP Basic Auth
    │   │       └── GlobalExceptionHandler.java        ← Centralised error responses
    │   │
    │   └── resources/
    │       ├── application.properties                 ← Database, mail, app config
    │       └── templates/email/
    │           ├── item-match.html                    ← Email: possible match found
    │           ├── reward-earned.html                 ← Email: you earned points
    │           └── generic-notification.html          ← Email: general alerts
    │
    └── test/
        └── java/com/university/lostandfound/notifications/
            ├── NotificationServiceTest.java           ← Unit tests for notifications
            └── RewardServiceTest.java                 ← Unit tests for rewards
```

---

## Features

### 1. In-App Notifications
- Every notification is saved to the MySQL database
- Users can retrieve all their notifications (newest first)
- Unread notifications are tracked separately
- Users can mark individual or all notifications as read
- Unread count endpoint for badge displays in the frontend

### 2. Email Alerts
- HTML emails sent asynchronously (non-blocking) via SMTP
- Three email types:
  - **Item Match** — tells the owner a possible match was found
  - **Reward Earned** — tells the user they received points
  - **Generic** — for general announcements
- Uses Mailtrap for safe email testing (no real emails sent during development)

### 3. Reward Points Ledger
- Every point transaction (earn or spend) is recorded as a ledger entry
- Points are earned by:
  - Submitting a found item → **+50 points**
  - Item being successfully claimed by owner → **+20 bonus points**
- Points can be redeemed (debited) — insufficient balance is rejected
- Full transaction history available per user
- Real-time balance calculation using a database query

### 4. Event Queue Consumption
- Uses **Spring Application Events** as an internal event bus
- Three event types are published by other modules and consumed here:

| Event | Triggered By | Action Taken |
|---|---|---|
| `ItemMatchedEvent` | Matching service | Notifies item owner via email + in-app |
| `FoundItemSubmittedEvent` | Found item module | Credits 50 points + sends reward email |
| `ItemClaimedEvent` | Claims module | Notifies owner + credits 20 bonus points to finder |

- Other modules call `/api/events/*` endpoints to trigger these events over REST

---

## Database Schema

### `notifications` table
| Column | Type | Description |
|---|---|---|
| id | BIGINT (PK) | Auto-incremented ID |
| user_id | BIGINT | ID of the user receiving the notification |
| type | VARCHAR | ITEM_MATCH, REWARD_EARNED, ITEM_CLAIMED, etc. |
| title | VARCHAR(255) | Short notification heading |
| message | TEXT | Full notification body |
| is_read | BOOLEAN | Whether the user has read it |
| channel | VARCHAR | IN_APP, EMAIL, or BOTH |
| reference_item_id | BIGINT | Optional: ID of the related item |
| created_at | DATETIME | When it was created |
| read_at | DATETIME | When it was marked as read |

### `reward_ledger` table
| Column | Type | Description |
|---|---|---|
| id | BIGINT (PK) | Auto-incremented ID |
| user_id | BIGINT | ID of the user |
| points | INT | Number of points in this transaction |
| transaction_type | VARCHAR | CREDIT (earn) or DEBIT (spend) |
| description | VARCHAR(255) | Human-readable reason |
| reference_id | BIGINT | Optional: related item/event ID |
| created_at | DATETIME | When this transaction occurred |

---

## API Endpoints

### Notifications — `/api/notifications`

| Method | URL | Description |
|---|---|---|
| `POST` | `/api/notifications` | Send a new notification to a user |
| `GET` | `/api/notifications/users/{userId}` | Get all notifications for a user |
| `GET` | `/api/notifications/users/{userId}/unread` | Get only unread notifications |
| `GET` | `/api/notifications/users/{userId}/unread-count` | Get count of unread notifications |
| `PATCH` | `/api/notifications/{id}/read?userId={userId}` | Mark one notification as read |
| `PATCH` | `/api/notifications/users/{userId}/read-all` | Mark all notifications as read |

#### Example — Send a notification
```json
POST /api/notifications
{
  "userId": 1,
  "type": "ITEM_MATCH",
  "title": "Possible Match Found",
  "message": "Your lost calculator may have been found at the library.",
  "channel": "BOTH",
  "referenceItemId": 42,
  "recipientEmail": "student@university.edu"
}
```

---

### Rewards — `/api/rewards`

| Method | URL | Description |
|---|---|---|
| `POST` | `/api/rewards/transactions` | Record a credit or debit transaction |
| `GET` | `/api/rewards/users/{userId}` | Get balance + full transaction history |
| `GET` | `/api/rewards/users/{userId}/balance` | Get current point balance only |

#### Example — Credit points
```json
POST /api/rewards/transactions
{
  "userId": 1,
  "points": 50,
  "transactionType": "CREDIT",
  "description": "Submitted found item: Blue Calculator",
  "referenceId": 42
}
```

#### Example — Response
```json
{
  "userId": 1,
  "balance": 120,
  "history": [
    {
      "id": 3,
      "points": 50,
      "transactionType": "CREDIT",
      "description": "Submitted found item: Blue Calculator",
      "createdAt": "2026-05-01T10:30:00"
    }
  ]
}
```

---

### Events — `/api/events` (called by other modules)

| Method | URL | Description |
|---|---|---|
| `POST` | `/api/events/item-matched` | Trigger match notification + email |
| `POST` | `/api/events/found-item-submitted` | Trigger reward credit for finder |
| `POST` | `/api/events/item-claimed` | Trigger return confirmation + bonus points |

#### Example — Item matched
```json
POST /api/events/item-matched
{
  "lostItemOwnerId": 5,
  "lostItemOwnerEmail": "student@university.edu",
  "lostItemName": "Blue Scientific Calculator",
  "foundItemId": 42,
  "foundItemDescription": "Blue Casio calculator with sticker",
  "foundLocation": "Main Library, 2nd Floor"
}
```

---

## Event System

The event flow works as follows:

```
Other Module (Matching Service)
        │
        │  POST /api/events/item-matched
        ▼
EventController  ──publishes──▶  ItemMatchedEvent
                                        │
                                        ▼
                              NotificationEventListener
                               ├── saves in-app notification  ──▶  notifications table
                               └── sends email alert           ──▶  Mailtrap inbox
```

This design means if you later want to use **RabbitMQ** or **Kafka** instead of REST events, you only change `NotificationEventListener` — the service logic stays the same.

---

## Email Templates

All email templates are in `src/main/resources/templates/email/` and use **Thymeleaf** for dynamic content.

| Template | When Sent |
|---|---|
| `item-match.html` | When a lost item potentially matches a found item |
| `reward-earned.html` | When a user earns reward points |
| `generic-notification.html` | For general purpose alerts |

During development, all emails are captured by **Mailtrap** and appear in your Mailtrap inbox at [mailtrap.io](https://mailtrap.io) — no real emails are sent.

---

## Setup & Running

### Prerequisites
- Java 21 JDK
- Maven 3.8+
- MySQL 8.0
- A [Mailtrap](https://mailtrap.io) account (free)

### Step 1 — Configure `application.properties`
Edit `src/main/resources/application.properties`:
```properties
# MySQL
spring.datasource.url=jdbc:mysql://localhost:3306/lost_found_notifications?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD

# Mailtrap SMTP
spring.mail.host=sandbox.smtp.mailtrap.io
spring.mail.port=2525
spring.mail.username=YOUR_MAILTRAP_USERNAME
spring.mail.password=YOUR_MAILTRAP_PASSWORD
```

### Step 2 — Build
```bash
mvn clean package -DskipTests
```

### Step 3 — Run
```bash
mvn spring-boot:run
```

The API starts at **http://localhost:8084**

### Step 4 — Authentication
Spring Security generates a password on startup. Look for this line in the console:
```
Using generated security password: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
```
Use username `user` and that password for all API calls.

---

## Testing

Run unit tests:
```bash
mvn test
```

Tests cover:
- `NotificationServiceTest` — sending notifications, marking as read, access control, unread count
- `RewardServiceTest` — crediting points, debiting with insufficient balance, balance calculation

---

## Integration with Other Modules

This module listens for events from:
- **Part 2 (Lost Item Module)** — no direct dependency
- **Part 3 (Found Item Module)** — calls `POST /api/events/found-item-submitted`
- **Matching Service** — calls `POST /api/events/item-matched`
- **Claims Service** — calls `POST /api/events/item-claimed`

This module runs on port **8084** and is independent of all other modules.
