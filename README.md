# Real-Time Chat Backend

A real-time messaging backend built with **Java 17**, **Spring Boot**, **Spring Security**, **WebSockets/STOMP**, **PostgreSQL**, and **Redis**. It provides authenticated user access, private/group conversation management, persistent messages, delivery/read receipts, notifications, and Redis-backed WebSocket presence tracking.

> **Project status:** Backend implementation and local Docker-based development. Cloud deployment and CI/CD are not included yet.

## Features

- **Authentication**
  - User registration and login.
  - BCrypt password hashing.
  - JWT access tokens with a 15-minute lifetime.
  - Refresh tokens with a 7-day lifetime and token rotation.
  - Session identifiers embedded in access tokens.
- **Conversations and messaging**
  - Create conversations and manage members.
  - Role-aware member management (including administrator-only member removal).
  - Persistent messages stored in PostgreSQL.
  - Paginated message retrieval and message search.
- **Real-time messaging**
  - WebSocket endpoint using STOMP.
  - JWT authentication during the STOMP `CONNECT` frame.
  - Conversation membership validation before subscribing to conversation topics.
  - Real-time delivery and read-receipt events.
- **Notifications**
  - Persistent new-message notifications.
  - Paginated notification retrieval and unread counts.
  - Mark notifications as read.
  - Push notifications to connected users over user-specific STOMP destinations.
- **Presence**
  - Redis-backed connection records and per-user connection indexes.
  - Heartbeat-based presence with a 60-second connection TTL.
  - Support for multiple active connections per user.
  - Lua scripts for atomic Redis updates.
  - Scheduled reconciliation of expired connection indexes.
- **Session revocation**
  - Redis Pub/Sub broadcasts session-revocation events.
  - Revoked sessions are rejected for subsequent inbound STOMP messages.
- **Developer experience**
  - Dockerfile and Docker Compose configuration.
  - OpenAPI/Swagger UI.
  - Request-ID logging.
  - Maven tests for application context, authentication service, and Redis presence behaviour.

## Technology Stack

| Area | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 4.0.7 |
| Security | Spring Security, BCrypt, JWT (JJWT 0.13.0) |
| Real-time communication | WebSocket, STOMP, Spring Messaging |
| Persistence | Spring Data JPA, Hibernate |
| Relational database | PostgreSQL 16 |
| In-memory data store | Redis 7 |
| API documentation | Springdoc OpenAPI / Swagger UI |
| Build | Maven |
| Containerization | Docker, Docker Compose |
| Testing | JUnit 5, Mockito, Spring Boot Test |

## Architecture

```mermaid
flowchart TB
    Client[Web / API Client]
    API[Spring Boot Application]
    Security[Spring Security + JWT]
    REST[REST Controllers]
    WS[WebSocket / STOMP]
    Services[Application Services]
    PG[(PostgreSQL)]
    Redis[(Redis)]
    PubSub[Redis Pub/Sub]

    Client -->|HTTP + Bearer JWT| API
    Client <-->|STOMP over WebSocket| WS
    API --> Security
    Security --> REST
    Security --> WS
    REST --> Services
    WS --> Services
    Services --> PG
    Services --> Redis
    Services --> PubSub
    PubSub --> Redis
```

### Main components

- **Authentication layer:** verifies credentials, issues signed JWT access tokens, and creates/rotates refresh tokens.
- **REST layer:** exposes authentication, conversation, message, and notification operations.
- **WebSocket layer:** authenticates STOMP connections, authorizes conversation subscriptions, routes messages, and handles receipts.
- **PostgreSQL:** stores users, refresh tokens, conversations, memberships, messages, receipts, and notifications.
- **Redis:** stores ephemeral WebSocket connection/presence data and distributes session-revocation events.

### Message flow

1. A client authenticates through the REST login endpoint and receives an access token and refresh token.
2. The client opens `/ws` and sends the access token in the STOMP `CONNECT` frame.
3. The inbound interceptor validates the token and associates the authenticated user with the STOMP session.
4. The client subscribes to `/topic/conversations/{conversationId}`. The server checks conversation membership before allowing the subscription.
5. The client sends a message to `/app/conversations/{conversationId}/messages`.
6. The message is persisted, and the server broadcasts the resulting message to the conversation topic.
7. Delivery and read acknowledgements are sent to the original sender through user-specific queues.

## API Reference

Base URL for the local Docker setup: `http://localhost:8080` (after applying the port configuration note in the setup section).

### Authentication

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register a user | Public |
| `POST` | `/api/auth/login` | Authenticate and obtain access/refresh tokens | Public |
| `POST` | `/api/auth/refresh` | Rotate refresh token and obtain a new access token | Public |

### Conversations and messages

All endpoints below require a valid access token.

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/conversations` | Create a conversation |
| `GET` | `/api/conversations/{conversationId}` | Get a conversation |
| `GET` | `/api/conversations/{conversationId}/messages` | Retrieve paginated messages |
| `POST` | `/api/conversations/{conversationId}/messages` | Send a message over REST |
| `GET` | `/api/conversations/{conversationId}/messages/search?query=...` | Search messages |
| `POST` | `/api/conversations/{conversationId}/members` | Add a member |
| `GET` | `/api/conversations/{conversationId}/members` | List conversation members |
| `DELETE` | `/api/conversations/{conversationId}/members/{userId}` | Remove a member (administrator only) |

Message pagination defaults to 20 items per page. The API validates supplied pagination parameters.

### Notifications

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/notifications` | Get the authenticated user's notifications |
| `GET` | `/api/notifications/unread-count` | Get unread notification count |
| `PATCH` | `/api/notifications/{notificationId}/read` | Mark a notification as read |

## WebSocket / STOMP Reference

- **Handshake endpoint:** `/ws`
- **Application destination prefix:** `/app`
- **Broker destination prefixes:** `/topic`, `/queue`
- **User destination prefix:** `/user`
- **Authentication:** include `Authorization: Bearer <access-token>` in the STOMP `CONNECT` frame.

| Client action | Destination | Purpose |
|---|---|---|
| `SEND` | `/app/conversations/{conversationId}/messages` | Send a conversation message |
| `SUBSCRIBE` | `/topic/conversations/{conversationId}` | Receive conversation messages |
| `SEND` | `/app/messages/{messageId}/delivered` | Acknowledge message delivery |
| `SEND` | `/app/messages/{messageId}/read` | Acknowledge message read |
| `SUBSCRIBE` | `/user/queue/delivery` | Receive delivery receipts |
| `SUBSCRIBE` | `/user/queue/read-receipts` | Receive read receipts |
| `SEND` | `/app/presence/heartbeat` | Refresh the current connection's presence |
| `SUBSCRIBE` | `/user/queue/notifications` | Receive real-time notifications |
| `SUBSCRIBE` | `/user/queue/errors` | Receive validation error responses |

Conversation topic subscriptions are checked against the authenticated user's conversation membership.

## Data Model

The main persisted domain entities include:

- **User** — account identity, email, username, password hash, role, and timestamps.
- **RefreshToken** — refresh token, associated user, session ID, creation time, and expiry.
- **Conversation** — conversation type and creation time.
- **ConversationMember** — user-to-conversation membership and member role.
- **Message** — sender, conversation, content, and creation time.
- **MessageReceipt** — per-recipient delivery/read state and timestamps.
- **Notification** — recipient, associated message, notification type, and read state.
- **Attachment** — attachment metadata entity. A complete file-upload/storage workflow is not documented as an implemented API feature.

## Redis Presence Design

Redis is used for ephemeral connection and presence state; PostgreSQL remains the persistent store for application data.

The implementation uses:

- `connection:{connectionId}` — a hash containing user ID, session ID, server ID, and creation time; expires after 60 seconds.
- `user:{userId}:connections` — a sorted set indexing a user's active connection IDs.
- `presence:connections` — a global sorted-set index used by scheduled reconciliation.

A client heartbeat refreshes the connection TTL and sorted-set scores. Disconnect handling removes the exact connection. Lua scripts keep related Redis changes atomic. A scheduled reconciliation task removes stale sorted-set entries left after connection keys expire.

Redis Pub/Sub uses the `session:revoked` channel to broadcast revocation events between application instances.

## Getting Started

### Prerequisites

- Java 17 (for running the application directly)
- Docker Desktop with Docker Compose
- Git
- Maven Wrapper (included in this repository)

### 1. Clone the repository

```bash
git clone https://github.com/LakshyaR36/real-time-chat-backend.git
cd real-time-chat-backend
```

### 2. Configure environment variables

Copy the example file:

**Windows PowerShell**
```powershell
Copy-Item .env.example .env
```

**macOS / Linux**
```bash
cp .env.example .env
```

Update `.env` with your own values. Do not commit `.env`.

```dotenv
DB_URL=jdbc:postgresql://postgres:5432/chat_backend
DB_USERNAME=postgres
DB_PASSWORD=replace_with_a_strong_password
JWT_SECRET=replace_with_a_base64_encoded_secret
```

`JWT_SECRET` must be a Base64-encoded key of sufficient length for the configured HMAC JWT signing algorithm. One way to generate a 256-bit random value is:

```bash
openssl rand -base64 32
```

The `DB_URL` above uses the Compose service hostname `postgres`, which is correct from inside the backend container.

### 3. Start the infrastructure and application

```bash
docker compose up -d --build
```

Check container status:

```bash
docker compose ps
```

Follow backend logs:

```bash
docker compose logs -f backend
```

Stop the stack:

```bash
docker compose down
```

To stop the stack and remove the PostgreSQL named volume as well (this deletes the persisted local database data):

```bash
docker compose down -v
```

### 4. Run directly from the host (optional)

When running the application from Windows/macOS/Linux rather than inside Docker, use the host-mapped PostgreSQL port and local Redis port:

```dotenv
DB_URL=jdbc:postgresql://localhost:5433/chat_backend
DB_USERNAME=postgres
DB_PASSWORD=your_database_password
JWT_SECRET=your_base64_encoded_secret
REDIS_HOST=localhost
REDIS_PORT=6379
```

Then run:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

The current `application.properties` sets `server.port=8001` for host-based development.

### Local and Docker ports

The project intentionally uses different ports for the two development environments:

- **IntelliJ / host-run Spring Boot instance:** `8001`. This avoids the port conflict with the Dockerized backend.
- **Dockerized backend:** `8080`, published by Compose as `8080:8080`.

The shared `application.properties` currently sets `server.port=8001`. Spring Boot therefore needs an environment override when it runs in Docker. Add `SERVER_PORT: 8080` to the backend service's existing `environment` section in `compose.yaml`:

```yaml
  backend:
    build: .
    container_name: chat-backend
    env_file:
      - .env
    ports:
      - "8080:8080"
    depends_on:
      - postgres
      - redis
    environment:
      REDIS_HOST: redis
      REDIS_PORT: 6379
      SERVER_PORT: 8080
```

Then recreate the backend container:

```bash
docker compose up -d --build
```

This keeps the IntelliJ instance on `8001` and the Docker instance on `8080`, without changing the host-run configuration.

## Configuration Reference

| Variable | Purpose | Example / default |
|---|---|---|
| `DB_URL` | JDBC connection URL | Compose: `jdbc:postgresql://postgres:5432/chat_backend` |
| `DB_USERNAME` | PostgreSQL username | `postgres` |
| `DB_PASSWORD` | PostgreSQL password | Set locally; never commit |
| `JWT_SECRET` | Base64 HMAC signing key | Generate a strong random key |
| `REDIS_HOST` | Redis hostname | Compose: `redis`; host run: `localhost` |
| `REDIS_PORT` | Redis port | `6379` |

The `.env.example` file is a template only. Replace its placeholder values in your local `.env` file.

## Running Tests

Run the full test suite:

**Windows PowerShell**
```powershell
.\mvnw.cmd clean test
```

**macOS / Linux**
```bash
./mvnw clean test
```

The test suite includes application-context loading, authentication service unit tests, and Redis presence integration tests. The application-context and Redis integration tests require the configured PostgreSQL and Redis services to be available.

## API Documentation

When the application is running, Swagger UI is available at:

```text
http://localhost:8080/swagger-ui/index.html
```

Use the actual host port configured for your running application if it differs from `8080`.

## Security Notes and Current Limitations

- Passwords are stored as BCrypt hashes, not plaintext.
- Access tokens are signed JWTs; refresh tokens are generated using secure random bytes and rotated when refreshed.
- Protected REST endpoints require authentication. STOMP connections are authenticated using the access token in the `CONNECT` frame.
- Conversation topic subscriptions are checked against conversation membership.
- The configured WebSocket endpoint currently allows all origin patterns (`*`). Restrict this to trusted frontend origins before production deployment.
- Session revocation is broadcast using Redis Pub/Sub. Revoked sessions are rejected for subsequent inbound STOMP messages; the current implementation does not explicitly force-close the underlying WebSocket transport.
- The in-memory simple STOMP broker is used; it is not a clustered message broker.
- Redis presence state is ephemeral and uses TTL/reconciliation.
- Production deployment, managed database/cache services, automated CI/CD, and production observability are future deployment work.

## Repository

**GitHub:** https://github.com/LakshyaR36/real-time-chat-backend

## License

No license has been added to this repository. Unless a license is added, others do not automatically receive permission to use, modify, or redistribute the code.
