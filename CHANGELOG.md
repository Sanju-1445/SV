# Changelog

All notable changes to SV Logics are documented here.

Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).  
Versioning follows [Semantic Versioning](https://semver.org/).

---

## [0.1.0] — 2026-07-10 — Phase 0 + Phase 1 MVP

### Added

**Infrastructure (Phase 0)**
- Monorepo structure with `svlogics-backend/`, `svlogics-web-main/`, `svlogics-web-admin/`
- `docker-compose.yml` — full local dev stack (PostgreSQL 16, Redis 7, all 10 services, both frontends)
- `infra/postgres/init.sql` — creates all 6 service databases on first boot
- Config Server (port 8888) — centralised Spring Cloud Config
- Eureka Server (port 8761) — Netflix service discovery
- API Gateway (port 8080) — JWT cookie auth filter, Redis rate limiting, routing
- Root `Makefile` with dev shortcuts (`make up`, `make logs`, `make run-main`, etc.)
- Dockerfiles for all services (multi-stage: build + slim runtime)
- Maven wrapper scripts for all backend services
- `.env.example` with full variable documentation
- Architecture Decision Records: ADR-001 (Auth), ADR-002 (Database), ADR-003 (Messaging)
- `CONTRIBUTING.md` with coding standards and review checklist
- Postman collection (`docs/SV-Logics-API.postman_collection.json`)

**Auth Service** (port 8081)
- User registration with email + password
- Login with httpOnly cookie token pair (access + refresh)
- JWT refresh token rotation with Redis blacklisting
- Password reset via token (token logged to console in Phase 1)
- Role management: STUDENT, INSTRUCTOR, ADMIN, SUPER_ADMIN
- User suspension by admins
- RFC 7807 `ProblemDetail` error responses via `GlobalExceptionHandler`
- Spring Security filter chain (stateless, cookie-based)
- Integration tests with Testcontainers

**User Service** (port 8082)
- Student profiles (name, bio, avatar URL, phone)
- Instructor profiles (headline, expertise, payout details)
- Internal endpoint for profile creation after signup

**Course Service** (port 8083)
- Course catalog with search, category filter, and pagination
- Hierarchical categories (parent/subcategory)
- Course sections and lectures
- Course publish workflow (DRAFT → PENDING_REVIEW → PUBLISHED)
- Admin course status management (PUBLISHED, ARCHIVED)
- Pre-seeded categories: Development, Business, Design, Marketing, Data Science, Personal Development
- Lecture preview flag (non-enrolled users can see preview lectures)

**Enrollment Service** (port 8084)
- Course access control (enrollment check)
- Lecture-level progress tracking (watched seconds + completed flag)
- Idempotent enrollment grant (no duplicate enrollments)
- Certificate record stub
- Internal REST endpoint for payment-triggered enrollment

**Payment Service** (port 8085)
- Order creation (PENDING status)
- Mock payment endpoint (simulates gateway success, triggers enrollment)
- Order history per user
- Synchronous enrollment grant after payment

**Media Service** (port 8086)
- Phase 1 stub — returns placeholder video URL
- Phase 2 target: S3 upload presigned URLs + CloudFront signed streaming URLs

**Admin Service** (port 8087)
- Audit log trail (all admin actions recorded with admin ID, target, timestamp)
- User management: list users, suspend accounts
- Course moderation: approve (PUBLISH) or archive courses
- Platform settings table
- Aggregated stats endpoint

**Main Website** (`svlogics-web-main`, port 5173)
- Vite + React 18 + TypeScript + Tailwind CSS v3
- Dark theme with indigo/violet brand palette
- Home page: hero, stats, category grid, featured courses, CTA
- Course browse: search, category filter, pagination
- Course detail: curriculum accordion, enroll/buy flow (free + paid)
- Auth: login page with eye toggle, signup with password strength meter
- Student dashboard: enrolled courses, instructor section (for instructors)
- httpOnly cookie auth with automatic token refresh
- Zustand auth store (persisted, tokens in cookies only)
- React Hot Toast notifications

**Admin Console** (`svlogics-web-admin`, port 5174)
- Vite + React 18 + TypeScript + Tailwind CSS v3 (dark admin theme)
- Sidebar navigation with active state
- Login page (ADMIN/SUPER_ADMIN role check)
- Dashboard: platform stats, system status
- Users page: paginated table, suspend action
- Courses page: moderation table, approve/archive
- Audit logs: paginated trail

---

## Upcoming — Phase 2

- Real payment gateway (Razorpay / Stripe) with webhook handler
- Email service integration (SendGrid / SMTP)
- AWS S3 video upload + CloudFront signed streaming URLs
- Kafka event bus (replace synchronous REST calls)
- Certificate PDF generation
- Course ratings and reviews
- Search service with Elasticsearch
- Mobile app API (separate auth endpoint returning JSON tokens)
- Kubernetes deployment manifests (Helm charts)
- CI/CD pipeline (GitHub Actions)
