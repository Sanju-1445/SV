# SV Logics — Full-Stack E-Learning Platform

> **Phase 1 MVP** · Spring Boot 3 · React 18 · PostgreSQL 16 · Docker

SV Logics is a two-portal e-learning marketplace built on a microservices architecture:

- **`www.svlogics.com`** → `svlogics-web-main` — learner & instructor facing course marketplace
- **`admin.svlogics.com`** → `svlogics-web-admin` — internal staff admin console

Both frontends hit one API Gateway, which routes to the appropriate microservice.

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Repository Structure](#repository-structure)
3. [Prerequisites](#prerequisites)
4. [Quick Start (Docker — Recommended)](#quick-start-docker--recommended)
5. [Running Services Individually](#running-services-individually)
   - [Infrastructure Services](#infrastructure-services)
   - [Auth Service](#auth-service)
   - [User Service](#user-service)
   - [Course Service](#course-service)
   - [Enrollment Service](#enrollment-service)
   - [Payment Service](#payment-service)
   - [Media Service](#media-service)
   - [Admin Service](#admin-service)
6. [Running the Frontends](#running-the-frontends)
7. [Environment Variables Reference](#environment-variables-reference)
8. [Replacing Mock Data with Real Implementations](#replacing-mock-data-with-real-implementations)
   - [Real Payment Gateway (Razorpay / Stripe)](#real-payment-gateway-razorpay--stripe)
   - [Real Email Service (SMTP / SendGrid)](#real-email-service-smtp--sendgrid)
   - [Real Video Storage (S3 / Cloudfront)](#real-video-storage-s3--cloudfront)
   - [Event Bus (Kafka)](#event-bus-kafka)
   - [Production Database Setup](#production-database-setup)
9. [API Reference](#api-reference)
10. [Database Schema](#database-schema)
11. [Adding a New Service](#adding-a-new-service)
12. [Troubleshooting](#troubleshooting)

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Client Browsers                               │
│         svlogics-web-main (:5173)   svlogics-web-admin (:5174)      │
└───────────────────────┬─────────────────────┬───────────────────────┘
                        │ HTTP + httpOnly       │ HTTP + httpOnly
                        │ cookies              │ cookies
                        ▼                     ▼
           ┌────────────────────────────────────────┐
           │            API Gateway (:8080)          │
           │  • JWT cookie → Authorization header   │
           │  • Redis rate limiting                 │
           │  • Route to downstream services        │
           └──────────────┬─────────────────────────┘
                          │ Spring Cloud / Eureka
          ┌───────────────┼────────────────────────┐
          │               │                        │
    ┌─────▼─────┐  ┌──────▼──────┐  ┌─────────────▼──────┐
    │   auth    │  │    user     │  │      course         │
    │  (:8081)  │  │  (:8082)   │  │     (:8083)         │
    │  authdb   │  │   userdb   │  │     coursedb         │
    └───────────┘  └────────────┘  └────────────────────-─┘
          │               │                        │
    ┌─────▼─────┐  ┌──────▼──────┐  ┌─────────────▼──────┐
    │enrollment │  │   payment   │  │       admin         │
    │  (:8084)  │  │   (:8085)  │  │     (:8087)         │
    │enrollmentdb│ │  paymentdb  │  │     admindb         │
    └───────────┘  └────────────┘  └─────────────────────┘
                         │
                   ┌─────▼─────┐
                   │   media   │
                   │  (:8086)  │
                   │  (stub)   │
                   └───────────┘

Infrastructure:
  Config Server (:8888) ← provides config to all services
  Eureka Server  (:8761) ← service registry
  PostgreSQL     (:5432) ← 6 isolated databases
  Redis          (:6379) ← refresh token store + rate limiting
```

### Auth Strategy — httpOnly Cookie BFF Pattern

All tokens live in **httpOnly, SameSite=Strict cookies** — never in `localStorage`.

```
POST /api/v1/auth/login
  ↓
auth-service issues JWT pair
  ↓
Sets: Set-Cookie: access_token=<jwt>; HttpOnly; SameSite=Strict; Path=/
      Set-Cookie: refresh_token=<token>; HttpOnly; SameSite=Strict; Path=/api/v1/auth/refresh
  ↓
API Gateway reads access_token cookie
  ↓
Injects: Authorization: Bearer <jwt>  →  downstream service
```

---

## Repository Structure

```
d:\SV_LOGICS\
│
├── svlogics-backend/
│   ├── config-server/             Spring Cloud Config — centralized YAML configs
│   │   └── src/main/resources/
│   │       └── config/            service-name.yml files for each microservice
│   ├── eureka-server/             Netflix Eureka — service discovery
│   ├── api-gateway/               Spring Cloud Gateway — auth filter + routing
│   ├── auth-service/              User registration, JWT, password reset
│   ├── user-service/              Student/instructor profiles
│   ├── course-service/            Course catalog, sections, lectures, publish flow
│   ├── enrollment-service/        Course access, progress tracking
│   ├── payment-service/           Orders, mock payment, enrollment grant
│   ├── media-service/             Video URL stub (Phase 2: real S3 signed URLs)
│   └── admin-service/             Audit logs, course moderation, user management
│
├── svlogics-web-main/             React 18 + Vite + TypeScript + Tailwind
│   ├── src/
│   │   ├── components/            Navbar, Footer, CourseCard, ProtectedRoute...
│   │   ├── pages/                 HomePage, CoursesPage, CourseDetailPage, Login...
│   │   ├── services/              API service functions (auth, courses, payments...)
│   │   ├── store/                 Zustand auth store
│   │   ├── types/                 TypeScript entity interfaces
│   │   └── lib/                   Axios client with interceptors
│   └── Dockerfile
│
├── svlogics-web-admin/            React 18 + Vite + TypeScript + Tailwind (dark)
│   ├── src/
│   │   ├── components/            Sidebar, AdminLayout
│   │   ├── pages/                 Dashboard, Users, Courses, AuditLogs, Login
│   │   ├── store/                 Admin auth store (ADMIN/SUPER_ADMIN only)
│   │   └── lib/                   Axios client
│   └── Dockerfile
│
├── infra/
│   └── postgres/
│       └── init.sql               Creates all 6 service databases on first boot
│
├── docs/
│   └── adr/                       Architecture Decision Records
│       ├── ADR-001.md             Auth strategy
│       ├── ADR-002.md             Database strategy (DB-per-service)
│       └── ADR-003.md             Messaging strategy (Kafka deferred)
│
├── .env.example                   Copy → .env and fill secrets
├── docker-compose.yml             Full local dev stack
├── Makefile                       Convenience shortcuts
└── README.md
```

---

## Prerequisites

| Tool | Version | Purpose |
|------|---------|---------|
| Java JDK | 21+ | Backend services |
| Maven | 3.9+ | Build backend |
| Node.js | 20+ | Frontend dev |
| Docker Desktop | 24+ | Local full-stack |
| Docker Compose | v2 (built in) | Orchestration |
| Git | any | Source control |

> **Windows note:** Use PowerShell 7+ or Git Bash. The `&&` operator doesn't work in PowerShell 5 — use `;` instead or run commands separately.

---

## Quick Start (Docker — Recommended)

This boots the **entire stack** (Postgres, Redis, all 10 services, both frontends) with a single command.

### Step 1 — Clone and configure

```bash
git clone https://github.com/your-org/svlogics.git
cd svlogics

# Copy the example env file and fill in your secrets
cp .env.example .env
```

Open `.env` in any editor and fill in:

```env
# Required — change all of these
POSTGRES_PASSWORD=your_strong_database_password
JWT_SECRET=your_64_char_random_secret_here
INTERNAL_SERVICE_SECRET=your_internal_secret

# Keep these as-is for local dev
POSTGRES_USER=svlogics
POSTGRES_HOST=postgres
REDIS_HOST=redis
```

### Step 2 — Start everything

```bash
docker compose up -d
```

**First run takes ~3–5 minutes** (downloads images, builds all JARs, runs Flyway migrations).

### Step 3 — Verify all services are healthy

```bash
docker compose ps
# Every service should show "healthy"

# Check Eureka dashboard — all services should register
open http://localhost:8761
```

### Step 4 — Open the apps

| App | URL |
|-----|-----|
| **Main Website** | http://localhost:5173 |
| **Admin Console** | http://localhost:5174 |
| **API Gateway** | http://localhost:8080 |
| **Eureka Dashboard** | http://localhost:8761 |
| **Config Server** | http://localhost:8888 |

### Step 5 — Create your first admin user

```bash
# Register a normal user first via the main site signup, or via API:
curl -X POST http://localhost:8080/api/v1/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@svlogics.com","password":"Admin@1234","name":"Super Admin"}'

# Then promote to SUPER_ADMIN directly in Postgres:
docker compose exec postgres psql -U svlogics -d authdb -c \
  "UPDATE users SET role='SUPER_ADMIN' WHERE email='admin@svlogics.com';"
```

Now login at http://localhost:5174 with those credentials.

### Useful Makefile commands

```bash
make up           # Start full stack
make down         # Stop all containers
make logs         # Tail all logs
make logs-svc SVC=auth-service   # Tail one service
make db-shell DB=authdb          # Open psql for a service DB
make run-main     # Run main frontend dev server
make run-admin    # Run admin frontend dev server
```

---

## Running Services Individually

Use this approach when you want to develop/debug a single service while the rest run in Docker.

### Infrastructure Services

Start these first — other services depend on them.

```bash
# Start only infrastructure via Docker
docker compose up -d postgres redis config-server eureka-server api-gateway
```

Verify they're healthy before starting backend services:
```bash
curl http://localhost:8888/actuator/health      # Config Server
curl http://localhost:8761/actuator/health      # Eureka
curl http://localhost:8080/actuator/health      # API Gateway
```

---

### Auth Service

**What it does:** User registration, login, JWT access + refresh token issuance,  
password reset, role management, user suspension.

**Database:** `authdb` (PostgreSQL)

```bash
cd svlogics-backend/auth-service

# Run locally (infrastructure must be running in Docker)
./mvnw spring-boot:run

# Or with specific profile
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Run tests
./mvnw test
```

**Key endpoints:**

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/auth/signup` | Register new user |
| `POST` | `/api/v1/auth/login` | Login → sets httpOnly cookies |
| `POST` | `/api/v1/auth/refresh` | Rotate tokens (uses refresh_token cookie) |
| `POST` | `/api/v1/auth/logout` | Revoke token + clear cookies |
| `POST` | `/api/v1/auth/forgot-password` | Send reset email |
| `POST` | `/api/v1/auth/reset-password` | Set new password |
| `GET`  | `/api/v1/auth/me` | Get current user info |
| `PATCH`| `/api/v1/auth/users/{id}/role` | Change role (ADMIN only) |
| `POST` | `/api/v1/auth/users/{id}/suspend` | Suspend user (ADMIN only) |

**Swagger UI:** http://localhost:8081/swagger-ui.html

**Config file:** `svlogics-backend/config-server/src/main/resources/config/auth-service.yml`

---

### User Service

**What it does:** Student and instructor profile management. Profiles are  
auto-created on first access after signup.

**Database:** `userdb` (PostgreSQL)

```bash
cd svlogics-backend/user-service
./mvnw spring-boot:run
```

**Key endpoints:**

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/api/v1/users/me` | Get my profile |
| `PUT`  | `/api/v1/users/me` | Update my profile |
| `GET`  | `/api/v1/users/{id}` | Get any user's public profile |
| `GET`  | `/api/v1/users/instructors/{id}` | Get instructor public profile |
| `PUT`  | `/api/v1/users/instructors/me` | Update instructor profile |
| `POST` | `/api/v1/users/internal/create` | Create profile (internal, called after signup) |

**Swagger UI:** http://localhost:8082/swagger-ui.html

---

### Course Service

**What it does:** Course catalog management — create courses, add sections & lectures,  
manage publish workflow, category browsing.

**Database:** `coursedb` (PostgreSQL)

```bash
cd svlogics-backend/course-service
./mvnw spring-boot:run
```

**Key endpoints:**

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/api/v1/courses` | Browse published courses (search, filter, paginate) |
| `GET`  | `/api/v1/courses/{id}` | Get course detail with curriculum |
| `GET`  | `/api/v1/courses/categories` | List all categories |
| `POST` | `/api/v1/courses` | Create course (INSTRUCTOR) |
| `PUT`  | `/api/v1/courses/{id}` | Update course (owner only) |
| `POST` | `/api/v1/courses/{id}/publish` | Publish course (owner only) |
| `POST` | `/api/v1/courses/{id}/sections` | Add section |
| `POST` | `/api/v1/courses/{id}/sections/{sid}/lectures` | Add lecture |
| `GET`  | `/api/v1/courses/my` | Get instructor's own courses |
| `GET`  | `/api/v1/courses/admin/list` | All courses (ADMIN moderation) |
| `PATCH`| `/api/v1/courses/admin/{id}/status` | Update course status (ADMIN) |

**Swagger UI:** http://localhost:8083/swagger-ui.html

**Adding a new category:**
```sql
-- Connect to coursedb and insert:
docker compose exec postgres psql -U svlogics -d coursedb
INSERT INTO categories (name) VALUES ('AI & Machine Learning');
-- Or as a subcategory:
INSERT INTO categories (name, parent_id)
SELECT 'Deep Learning', id FROM categories WHERE name = 'Development';
```

---

### Enrollment Service

**What it does:** Controls which users can access which courses. Tracks  
lecture-level progress. Grants enrollments when payment succeeds.

**Database:** `enrollmentdb` (PostgreSQL)

```bash
cd svlogics-backend/enrollment-service
./mvnw spring-boot:run
```

**Key endpoints:**

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/api/v1/enrollments/my` | Get all my enrolled courses |
| `GET`  | `/api/v1/enrollments/my/{courseId}` | Get enrollment for one course |
| `GET`  | `/api/v1/enrollments/check/{courseId}` | Is current user enrolled? |
| `PUT`  | `/api/v1/enrollments/my/{courseId}/lectures/{lectureId}/progress` | Update progress |
| `POST` | `/api/v1/enrollments/internal/grant` | Grant enrollment (internal — payment-service only) |

**Manual enrollment (testing/gifting):**
```sql
-- Directly grant enrollment to a user
docker compose exec postgres psql -U svlogics -d enrollmentdb
INSERT INTO enrollments (user_id, course_id)
VALUES ('user-uuid-here', 'course-uuid-here')
ON CONFLICT DO NOTHING;
```

**Swagger UI:** http://localhost:8084/swagger-ui.html

---

### Payment Service

**What it does:** Creates orders and processes payments. In Phase 1, uses  
a mock endpoint that simulates a successful payment. Calls enrollment-service  
internally after payment succeeds.

**Database:** `paymentdb` (PostgreSQL)

```bash
cd svlogics-backend/payment-service
./mvnw spring-boot:run
```

**Key endpoints:**

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/payments/orders` | Create a new order |
| `POST` | `/api/v1/payments/orders/{id}/mock-pay` | Simulate successful payment |
| `GET`  | `/api/v1/payments/orders/my` | Get my order history |
| `GET`  | `/api/v1/payments/orders/{id}` | Get one order detail |

**Complete purchase flow (cURL example):**
```bash
# 1. Login (gets cookies)
curl -c cookies.txt -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"student@test.com","password":"Pass@1234"}'

# 2. Create order
ORDER=$(curl -b cookies.txt -X POST http://localhost:8080/api/v1/payments/orders \
  -H "Content-Type: application/json" \
  -d '{"courseId":"<course-uuid>","amount":999.00}' | python -m json.tool)
echo $ORDER

# 3. Mock pay (triggers enrollment)
ORDER_ID=$(echo $ORDER | python -c "import sys,json; print(json.load(sys.stdin)['id'])")
curl -b cookies.txt -X POST http://localhost:8080/api/v1/payments/orders/$ORDER_ID/mock-pay
```

**Swagger UI:** http://localhost:8085/swagger-ui.html

---

### Media Service

**What it does:** In Phase 1 — returns a stub video URL. In Phase 2 — will  
generate signed S3/CloudFront URLs after verifying enrollment.

**No database** (stateless stub)

```bash
cd svlogics-backend/media-service
./mvnw spring-boot:run
```

**Key endpoints:**

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/api/v1/media/{assetId}/url` | Get streaming URL (stub in Phase 1) |
| `GET`  | `/api/v1/media/health` | Health check |

**Swagger UI:** http://localhost:8086/swagger-ui.html

---

### Admin Service

**What it does:** Staff-only aggregation service. Proxies requests to other  
services, writes audit logs for every admin action, exposes platform stats.

**Database:** `admindb` (PostgreSQL, for audit logs + platform settings)

```bash
cd svlogics-backend/admin-service
./mvnw spring-boot:run
```

**Key endpoints:**

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/api/v1/admin/users` | Paginated user list |
| `POST` | `/api/v1/admin/users/{id}/suspend` | Suspend user (writes audit log) |
| `GET`  | `/api/v1/admin/courses` | Course moderation queue |
| `PATCH`| `/api/v1/admin/courses/{id}/status` | Approve / archive course |
| `GET`  | `/api/v1/admin/audit-logs` | Paginated audit trail |
| `GET`  | `/api/v1/admin/stats` | Platform stats summary |

**Swagger UI:** http://localhost:8087/swagger-ui.html

---

## Running the Frontends

### Main Website (svlogics-web-main)

```bash
cd svlogics-web-main

# Install dependencies (first time only)
npm install

# Start dev server
npm run dev
# → http://localhost:5173

# Production build
npm run build
# → dist/ folder
```

**Pages:**
- `/` — Home (hero, categories, featured courses)
- `/courses` — Browse with search + filter
- `/courses/:id` — Course detail + enroll
- `/login` — Login
- `/signup` — Register
- `/dashboard` — Student/instructor dashboard (protected)

**Changing the API base URL:**
```bash
# .env.local (already created)
VITE_API_BASE_URL=http://localhost:8080

# For staging:
VITE_API_BASE_URL=https://api.staging.svlogics.com
```

---

### Admin Console (svlogics-web-admin)

```bash
cd svlogics-web-admin

# Install dependencies (first time only)
npm install

# Start dev server
npm run dev
# → http://localhost:5174

# Production build
npm run build
```

**Pages:**
- `/login` — Admin login (ADMIN/SUPER_ADMIN only)
- `/dashboard` — Platform stats + system status
- `/users` — User list + suspend action
- `/courses` — Course moderation (approve/archive)
- `/audit` — Audit log trail
- `/settings` — Platform settings (stub)

---

## Environment Variables Reference

Copy `.env.example` → `.env` and set each value:

```env
# ── Database ─────────────────────────────────────────────────────────
POSTGRES_USER=svlogics
POSTGRES_PASSWORD=CHANGE_ME_STRONG_PASSWORD
POSTGRES_HOST=postgres          # 'postgres' in Docker, 'localhost' for local dev
POSTGRES_PORT=5432

# ── Auth / JWT ────────────────────────────────────────────────────────
# MUST be at least 256 bits (32 chars). Generate with:
#   openssl rand -hex 32
JWT_SECRET=CHANGE_ME_USE_STRONG_RANDOM_SECRET_AT_LEAST_256_BITS

# Access token expiry in milliseconds (default: 15 minutes = 900000)
JWT_ACCESS_TOKEN_EXPIRY_MS=900000

# Refresh token expiry in days (default: 7)
JWT_REFRESH_TOKEN_EXPIRY_DAYS=7

# ── Internal Service Auth ─────────────────────────────────────────────
# Shared secret for service-to-service calls (payment → enrollment etc.)
INTERNAL_SERVICE_SECRET=CHANGE_ME_INTERNAL_SECRET

# ── Redis ─────────────────────────────────────────────────────────────
REDIS_HOST=redis               # 'redis' in Docker, 'localhost' for local dev
REDIS_PORT=6379

# ── Cookie Settings ───────────────────────────────────────────────────
COOKIE_SECURE=false            # Set to 'true' in production (requires HTTPS)
COOKIE_DOMAIN=localhost        # Set to '.svlogics.com' in production
COOKIE_SAME_SITE=Strict

# ── Service URLs (for service-to-service calls) ───────────────────────
EUREKA_SERVER_URL=http://eureka-server:8761/eureka
CONFIG_SERVER_URL=http://config-server:8888
ENROLLMENT_SERVICE_URL=http://enrollment-service:8084
AUTH_SERVICE_URL=http://auth-service:8081
USER_SERVICE_URL=http://user-service:8082
COURSE_SERVICE_URL=http://course-service:8083

# ── Email (Phase 1: logs to console; Phase 2: set real SMTP) ─────────
# MAIL_HOST=smtp.sendgrid.net
# MAIL_PORT=587
# MAIL_USERNAME=apikey
# MAIL_PASSWORD=your_sendgrid_api_key

# ── Payment Gateway (Phase 1: mock; Phase 2: uncomment) ───────────────
# RAZORPAY_KEY_ID=rzp_live_xxxx
# RAZORPAY_KEY_SECRET=your_secret
# STRIPE_SECRET_KEY=sk_live_xxxx

# ── S3 / Media (Phase 1: stub; Phase 2: uncomment) ────────────────────
# AWS_ACCESS_KEY_ID=your_key
# AWS_SECRET_ACCESS_KEY=your_secret
# AWS_S3_BUCKET=svlogics-media
# AWS_CLOUDFRONT_DOMAIN=cdn.svlogics.com
# AWS_REGION=ap-south-1
```

**Generating a strong JWT secret:**
```bash
# Linux/macOS:
openssl rand -hex 32

# Windows PowerShell:
[System.Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))

# Node.js (any platform):
node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"
```

---

## Replacing Mock Data with Real Implementations

### Real Payment Gateway (Razorpay / Stripe)

**Phase 1** uses `POST /api/v1/payments/orders/{id}/mock-pay` which immediately marks the order as paid.

**To integrate Razorpay:**

1. Add the Razorpay Java SDK to `payment-service/pom.xml`:

```xml
<dependency>
    <groupId>com.razorpay</groupId>
    <artifactId>razorpay-java</artifactId>
    <version>1.4.3</version>
</dependency>
```

2. Add config to `payment-service/src/main/resources/application.yml`:

```yaml
razorpay:
  key-id: ${RAZORPAY_KEY_ID}
  key-secret: ${RAZORPAY_KEY_SECRET}
```

3. Create `RazorpayService.java` in the payment-service:

```java
@Service
public class RazorpayService {
    private final RazorpayClient client;

    public RazorpayService(
        @Value("${razorpay.key-id}") String keyId,
        @Value("${razorpay.key-secret}") String keySecret) throws RazorpayException {
        this.client = new RazorpayClient(keyId, keySecret);
    }

    public String createRazorpayOrder(BigDecimal amount, String currency) throws RazorpayException {
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amount.multiply(BigDecimal.valueOf(100)).intValue()); // paise
        orderRequest.put("currency", currency);
        orderRequest.put("receipt", "rcpt_" + UUID.randomUUID().toString().replace("-","").substring(0,10));
        Order order = client.orders.create(orderRequest);
        return order.get("id");
    }

    public boolean verifyWebhookSignature(String payload, String signature, String secret) {
        return Utils.verifyWebhookSignature(payload, signature, secret);
    }
}
```

4. Add a webhook endpoint to `PaymentController.java`:

```java
@PostMapping("/webhook/razorpay")
public ResponseEntity<Void> razorpayWebhook(
        @RequestBody String payload,
        @RequestHeader("X-Razorpay-Signature") String signature) {
    
    boolean valid = razorpayService.verifyWebhookSignature(payload, signature, razorpaySecret);
    if (!valid) return ResponseEntity.status(400).build();
    
    // Parse event, check event type = "payment.captured"
    // Update order status to PAID, call enrollment-service
    paymentService.handleWebhookSuccess(payload);
    return ResponseEntity.ok().build();
}
```

5. Remove or disable the `/mock-pay` endpoint in production.

---

### Real Email Service (SMTP / SendGrid)

**Phase 1** logs password reset tokens to the console.

**To integrate real email:**

1. Add Spring Mail to `auth-service/pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

2. Add to `auth-service/src/main/resources/application.yml`:

```yaml
spring:
  mail:
    host: ${MAIL_HOST:smtp.gmail.com}
    port: ${MAIL_PORT:587}
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}
    properties:
      mail:
        smtp:
          auth: true
          starttls:
            enable: true
```

3. Create `EmailService.java` in auth-service:

```java
@Service
public class EmailService {
    private final JavaMailSender mailSender;
    
    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendPasswordResetEmail(String toEmail, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("noreply@svlogics.com");
        message.setTo(toEmail);
        message.setSubject("Reset your SV Logics password");
        message.setText("Click the link to reset your password:\n\n" +
            frontendUrl + "/reset-password?token=" + token + "\n\n" +
            "This link expires in 1 hour.");
        mailSender.send(message);
    }

    public void sendWelcomeEmail(String toEmail, String name) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Welcome to SV Logics, " + name + "!");
        message.setText("Your account is ready. Start learning today: " + frontendUrl);
        mailSender.send(message);
    }
}
```

4. In `AuthService.java`, find the `forgotPassword()` method and replace the `log.info()` line:

```java
// Replace this:
log.info("[DEV] Password reset token for {}: {}", request.email(), token.getToken());

// With this:
emailService.sendPasswordResetEmail(request.email(), token.getToken());
```

---

### Real Video Storage (S3 / CloudFront)

**Phase 1** returns a placeholder URL from media-service.

**To integrate AWS S3:**

1. Add AWS SDK to `media-service/pom.xml`:

```xml
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>s3</artifactId>
    <version>2.25.0</version>
</dependency>
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>cloudfront</artifactId>
    <version>2.25.0</version>
</dependency>
```

2. Create `MediaService.java` in media-service:

```java
@Service
public class MediaService {

    @Value("${aws.s3.bucket}")
    private String bucket;

    @Value("${aws.cloudfront.domain}")
    private String cloudfrontDomain;

    @Value("${aws.cloudfront.key-pair-id}")
    private String keyPairId;

    @Value("${aws.cloudfront.private-key-path}")
    private String privateKeyPath;

    private final S3Presigner s3Presigner;
    private final EnrollmentCheckClient enrollmentClient; // Feign/RestTemplate client

    /**
     * Generate a signed CloudFront URL valid for 2 hours.
     * Validates enrollment before issuing URL.
     */
    public SignedUrlResponse getSignedUrl(UUID lectureId, UUID userId) {
        // 1. Verify enrollment via enrollment-service
        if (!enrollmentClient.isEnrolled(userId, lectureId)) {
            throw new AccessDeniedException("Not enrolled in this course");
        }
        
        // 2. Build CloudFront signed URL
        String resourceUrl = "https://" + cloudfrontDomain + "/lectures/" + lectureId + "/video.m3u8";
        
        SignedUrl signedUrl = CloudFrontUrlSigner.getSignedURLWithCannedPolicy(
            resourceUrl,
            keyPairId,
            new File(privateKeyPath),
            Date.from(Instant.now().plus(2, ChronoUnit.HOURS))
        );
        
        return new SignedUrlResponse(lectureId, signedUrl.toString(), 7200);
    }

    /**
     * Generate S3 presigned URL for instructor video upload.
     */
    public String getUploadPresignedUrl(UUID lectureId, String contentType) {
        PutObjectPresignRequest request = PutObjectPresignRequest.builder()
            .signatureDuration(Duration.ofMinutes(30))
            .putObjectRequest(r -> r.bucket(bucket).key("lectures/" + lectureId + "/raw").contentType(contentType))
            .build();
        return s3Presigner.presignPutObject(request).url().toString();
    }
}
```

3. Add to `application.yml`:

```yaml
aws:
  s3:
    bucket: ${AWS_S3_BUCKET}
  cloudfront:
    domain: ${AWS_CLOUDFRONT_DOMAIN}
    key-pair-id: ${AWS_CLOUDFRONT_KEY_PAIR_ID}
    private-key-path: ${AWS_CLOUDFRONT_PRIVATE_KEY_PATH:/secrets/cloudfront.pem}
  region: ${AWS_REGION:ap-south-1}
```

---

### Event Bus (Kafka)

**Phase 1** uses synchronous REST calls between services. When load increases, replace with Kafka events.

**To add Kafka:**

1. Add to each service's `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.kafka</groupId>
    <artifactId>spring-kafka</artifactId>
</dependency>
```

2. In `docker-compose.yml`, add:

```yaml
zookeeper:
  image: confluentinc/cp-zookeeper:7.6.0
  environment:
    ZOOKEEPER_CLIENT_PORT: 2181
  networks: [svlogics-net]

kafka:
  image: confluentinc/cp-kafka:7.6.0
  depends_on: [zookeeper]
  ports: ["9092:9092"]
  environment:
    KAFKA_BROKER_ID: 1
    KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
    KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
    KAFKA_AUTO_CREATE_TOPICS_ENABLE: "true"
  networks: [svlogics-net]
```

3. Replace the synchronous REST call in `PaymentService.java`:

```java
// Replace this REST call:
restTemplate.postForEntity(enrollmentServiceUrl + "/api/v1/enrollments/internal/grant", ...);

// With this Kafka event:
@Autowired KafkaTemplate<String, PaymentSuccessEvent> kafkaTemplate;

kafkaTemplate.send("payment.success", new PaymentSuccessEvent(orderId, userId, courseId));
```

4. In `enrollment-service`, add a consumer:

```java
@KafkaListener(topics = "payment.success", groupId = "enrollment-service")
public void handlePaymentSuccess(PaymentSuccessEvent event) {
    enrollmentService.grantEnrollment(new GrantEnrollmentRequest(event.userId(), event.courseId()));
}
```

---

### Production Database Setup

For production, each service should connect to its own database server/instance.

**Option A: Managed PostgreSQL (AWS RDS / Supabase / Neon)**

Update each service's environment:
```env
# auth-service
POSTGRES_HOST=auth-db.us-east-1.rds.amazonaws.com
POSTGRES_PORT=5432
POSTGRES_USER=auth_user
POSTGRES_PASSWORD=secure_password

# course-service
POSTGRES_HOST=course-db.us-east-1.rds.amazonaws.com
...
```

**Option B: Single Postgres with separate databases (staging)**

The `init.sql` already creates all databases in a single Postgres instance, which is fine for staging. Just change the connection passwords and enable SSL:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://your-host:5432/authdb?sslmode=require
```

**Running Flyway migrations manually:**
```bash
# If auto-migration is disabled, run manually:
cd svlogics-backend/auth-service
./mvnw flyway:migrate -Dflyway.url=jdbc:postgresql://prod-host:5432/authdb \
  -Dflyway.user=auth_user -Dflyway.password=secret
```

---

## API Reference

### Authentication Headers

All protected endpoints require the `Authorization` header, which is automatically  
injected by the API Gateway from the `access_token` cookie. When calling directly  
(e.g., Postman/cURL), include:

```
Authorization: Bearer <your_access_token>
```

### Common Response Formats

**Success:**
```json
{
  "userId": "uuid",
  "email": "user@example.com",
  "role": "STUDENT"
}
```

**Error (RFC 7807 Problem Detail):**
```json
{
  "type": "/errors/auth",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Invalid credentials",
  "timestamp": "2026-01-01T00:00:00Z"
}
```

**Paginated list:**
```json
{
  "content": [...],
  "totalElements": 42,
  "totalPages": 3,
  "number": 0,
  "size": 20
}
```

### Swagger / OpenAPI Docs

Each service exposes Swagger UI:

| Service | URL |
|---------|-----|
| Auth | http://localhost:8081/swagger-ui.html |
| User | http://localhost:8082/swagger-ui.html |
| Course | http://localhost:8083/swagger-ui.html |
| Enrollment | http://localhost:8084/swagger-ui.html |
| Payment | http://localhost:8085/swagger-ui.html |
| Media | http://localhost:8086/swagger-ui.html |
| Admin | http://localhost:8087/swagger-ui.html |

---

## Database Schema

### authdb

```sql
users               -- id, email, password_hash, role, status, created_at
refresh_tokens      -- id, user_id, token_hash, revoked, expires_at
password_reset_tokens -- id, user_id, token, expires_at, used
```

### userdb

```sql
profiles            -- user_id (FK → authdb.users.id), name, bio, avatar_url, phone
instructor_profiles -- user_id (FK → profiles), headline, expertise, payout_details_json
```

### coursedb

```sql
categories    -- id, name, parent_id (self-ref)
courses       -- id, instructor_id, title, description, price, status, category_id...
sections      -- id, course_id, title, position
lectures      -- id, section_id, title, video_url, duration_seconds, is_preview...
```

### enrollmentdb

```sql
enrollments      -- id, user_id, course_id, purchased_at (UNIQUE user_id+course_id)
lecture_progress -- id, enrollment_id, lecture_id, watched_seconds, completed
certificates     -- id, enrollment_id, issued_at, certificate_url
```

### paymentdb

```sql
orders        -- id, user_id, course_id, amount, status (PENDING|PAID|FAILED|REFUNDED)
transactions  -- id, order_id, gateway_ref, status, paid_at
```

### admindb

```sql
audit_logs         -- id, admin_id, action, target_type, target_id, details, timestamp
platform_settings  -- key, value, updated_at
```

---

## Adding a New Service

Follow this checklist when adding a new microservice:

1. **Create directory:** `svlogics-backend/new-service/`

2. **Copy a similar `pom.xml`** (e.g., from `user-service`) and update:
   - `artifactId` → `new-service`
   - `name` and `description`

3. **Create the main class:**
```java
@SpringBootApplication
@EnableDiscoveryClient
public class NewServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NewServiceApplication.class, args);
    }
}
```

4. **Add `application.yml`** (copy from another service, change `name` and `port`)

5. **Add config to Config Server:**
```
svlogics-backend/config-server/src/main/resources/config/new-service.yml
```

6. **Add Flyway migrations** in `src/main/resources/db/migration/V1__*.sql`

7. **Add database to `infra/postgres/init.sql`:**
```sql
CREATE DATABASE newservicedb;
GRANT ALL PRIVILEGES ON DATABASE newservicedb TO $POSTGRES_USER;
```

8. **Add SecurityConfig** (stateless, all-permit — gateway enforces auth)

9. **Add to `docker-compose.yml`:**
```yaml
new-service:
  build:
    context: ./svlogics-backend/new-service
  environment:
    <<: *common-env
    NEW_SERVICE_PORT: 808X
  depends_on:
    postgres:
      condition: service_healthy
    eureka-server:
      condition: service_healthy
```

10. **Add routes to API Gateway** in `config-server/src/main/resources/config/api-gateway.yml`:
```yaml
- id: new-service
  uri: lb://new-service
  predicates:
    - Path=/api/v1/new/**
```

11. **Create Dockerfile** (copy from any service, update EXPOSE port)

---

## Troubleshooting

### Services won't start

```bash
# Check container logs
docker compose logs auth-service --tail=50

# Most common: config-server or eureka not ready yet
# Solution: wait ~60s and retry, or restart the service
docker compose restart auth-service
```

### Database connection refused

```bash
# Verify postgres is healthy
docker compose ps postgres

# Test connection manually
docker compose exec postgres psql -U svlogics -d authdb -c "\dt"

# Check if databases were created
docker compose exec postgres psql -U svlogics -c "\l"
```

### JWT errors / 401 on all requests

```bash
# Ensure JWT_SECRET is identical in .env and all service environments
# The Gateway and all services must use the SAME secret

# Quick check:
docker compose exec api-gateway env | grep JWT_SECRET
docker compose exec auth-service env | grep JWT_SECRET
# Both must match
```

### Flyway migration errors

```bash
# If a migration was partially applied, clean and re-run (DEV ONLY — destroys data!)
docker compose exec auth-service \
  java -jar app.jar --spring.flyway.clean-on-validation-error=true

# Or manually fix in psql:
docker compose exec postgres psql -U svlogics -d authdb \
  -c "DELETE FROM flyway_schema_history WHERE success = false;"
```

### Frontend build errors

```bash
# Clear node_modules and reinstall
cd svlogics-web-main
rm -rf node_modules .vite dist
npm install
npm run build
```

### Services not registering with Eureka

```bash
# Check Eureka dashboard at http://localhost:8761
# If a service is missing, check its logs for "Cannot execute request on any known server"
# This means it can't reach Eureka — check EUREKA_SERVER_URL env var

docker compose exec auth-service env | grep EUREKA
# Should show: EUREKA_SERVER_URL=http://eureka-server:8761/eureka
```

### Ports already in use

```bash
# Find what's using the port (Windows PowerShell):
netstat -ano | findstr :8080

# Kill the process:
taskkill /PID <pid> /F
```

---

## Security Checklist (Before Production)

- [ ] Change all secrets in `.env` (never use defaults)
- [ ] Set `COOKIE_SECURE=true` (requires HTTPS)
- [ ] Set `COOKIE_DOMAIN=.svlogics.com`
- [ ] Use strong `JWT_SECRET` (≥256 bits)
- [ ] Enable Postgres SSL connections
- [ ] Disable Swagger UI in production (set `springdoc.swagger-ui.enabled=false`)
- [ ] Enable CORS policy in API Gateway (restrict to your domains)
- [ ] Set `spring.jpa.hibernate.ddl-auto=validate` (never `update` in prod)
- [ ] Remove `/mock-pay` endpoint from payment-service
- [ ] Configure Redis with password
- [ ] Add HTTPS/TLS termination (nginx/load balancer in front of gateway)
- [ ] Review all `INTERNAL_SERVICE_SECRET` usages

---

## License

Copyright © 2026 SV Logics. All rights reserved.
