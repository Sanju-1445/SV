# Contributing to SV Logics

Thank you for contributing! This guide covers the conventions we follow across  
the backend and frontend codebases.

---

## Table of Contents

- [Development Setup](#development-setup)
- [Git Workflow](#git-workflow)
- [Backend Conventions (Spring Boot)](#backend-conventions-spring-boot)
- [Frontend Conventions (React)](#frontend-conventions-react)
- [Adding a New API Endpoint](#adding-a-new-api-endpoint)
- [Database Migration Guidelines](#database-migration-guidelines)
- [Testing Guidelines](#testing-guidelines)
- [Code Review Checklist](#code-review-checklist)

---

## Development Setup

```bash
# 1. Fork and clone
git clone https://github.com/your-fork/svlogics.git
cd svlogics

# 2. Start infrastructure only (leaves services for local dev)
docker compose up -d postgres redis config-server eureka-server api-gateway

# 3. Run the service you're working on locally
cd svlogics-backend/course-service
./mvnw spring-boot:run

# 4. Run a frontend
cd svlogics-web-main
npm run dev
```

---

## Git Workflow

We use **GitHub Flow**: feature branches → PR → main.

### Branch Naming

```
feature/add-certificate-generation
fix/enrollment-double-grant-bug
chore/update-spring-boot-version
docs/add-payment-webhook-guide
```

### Commit Messages

Follow [Conventional Commits](https://www.conventionalcommits.org/):

```
feat(course): add lecture reordering endpoint
fix(auth): refresh token rotation race condition
chore(deps): upgrade spring-boot to 3.3.1
docs(readme): add Razorpay integration guide
test(enrollment): add integration test for duplicate enrollment
```

### Pull Request Rules

- Every PR needs at least 1 reviewer approval
- All CI checks must pass (tests + build)
- PR description must explain **what** changed and **why**
- Link to the relevant issue/ticket if applicable

---

## Backend Conventions (Spring Boot)

### Package Structure

```
com.svlogics.<service>/
├── <ServiceName>Application.java   ← Main class
├── config/                          ← SecurityConfig, WebConfig, etc.
├── controller/                      ← REST controllers
├── domain/                          ← JPA entities + enums
├── dto/                             ← Records for request/response
├── exception/                       ← Custom exceptions + GlobalExceptionHandler
├── repository/                      ← JPA repositories
└── service/                         ← Business logic
```

### Controller Rules

1. Controllers are thin — delegate ALL logic to services.
2. Use `@ResponseStatus` on class or method level instead of returning `ResponseEntity` when possible.
3. Always validate with `@Valid` on request bodies.
4. Use Java `record` types for DTOs:

```java
// ✅ Good
public record CreateCourseRequest(
    @NotBlank @Size(max = 200) String title,
    @NotBlank String description,
    @NotNull @DecimalMin("0.00") BigDecimal price
) {}

// ❌ Bad — mutable class with getters
public class CreateCourseRequest {
    private String title;
    // ...
}
```

### Service Rules

1. Services should NOT access `HttpServletRequest` — extract userId in the controller and pass it in.
2. Use `@Transactional` on public methods that write to the database.
3. Throw typed exceptions, never `RuntimeException` directly:

```java
// ✅
throw new CourseNotFoundException("Course not found: " + id);

// ❌
throw new RuntimeException("not found");
```

4. Do NOT use Lombok `@Data` on JPA entities (causes issues with bidirectional relationships). Use `@Getter @Setter` or explicit methods.

### Error Handling

All services use RFC 7807 `ProblemDetail` via `GlobalExceptionHandler`.  
Add new exception types to the handler:

```java
@ExceptionHandler(CourseNotFoundException.class)
public ProblemDetail handleCourseNotFound(CourseNotFoundException ex) {
    ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
    pd.setTitle("Course Not Found");
    pd.setDetail(ex.getMessage());
    return pd;
}
```

### Security

- **Never** use `permitAll()` for a sensitive endpoint in `SecurityConfig`.
- The API Gateway enforces auth — downstream services trust the injected `Authorization` header.
- Internal endpoints (called by other services) must validate `X-Internal-Secret`.

### Logging

Use SLF4J with `private static final Logger log = LoggerFactory.getLogger(ClassName.class);`

```java
// ✅ Use structured logging with placeholders
log.info("User {} enrolled in course {}", userId, courseId);

// ❌ Never use string concatenation in log statements (performance)
log.info("User " + userId + " enrolled in course " + courseId);

// ❌ Never log passwords, tokens, or PII
log.debug("Login attempt for {} with password {}", email, password); // NEVER
```

---

## Frontend Conventions (React)

### File Structure

```
src/
├── components/     ← Reusable UI components (no data fetching)
├── pages/          ← Route-level components (may use React Query)
├── layouts/        ← Layout wrappers (Navbar + Footer, Sidebar + Content)
├── services/       ← API functions (axios calls only)
├── store/          ← Zustand stores
├── types/          ← TypeScript interfaces/types
└── lib/            ← Shared utilities (axios instance, helpers)
```

### Component Rules

1. **Components do NOT fetch data.** Use custom hooks or pass data as props.
2. Pages use `useQuery` / `useMutation` — components receive data as props.
3. All interactive elements MUST have a unique `id` attribute (accessibility + testing).
4. Use Tailwind utility classes via the design system (defined in `index.css`), not ad-hoc.

```tsx
// ✅ Good — use design system classes
<button className="btn btn-primary">Enroll</button>

// ❌ Bad — ad-hoc utility spam
<button className="bg-indigo-600 text-white px-4 py-2 rounded hover:bg-indigo-500">
```

### State Management

- **Server state:** React Query (`useQuery`, `useMutation`, `useQueryClient`)
- **Client/global state:** Zustand (only for auth user info currently)
- **Form state:** React Hook Form + Zod

### Naming Conventions

```
ComponentName.tsx    → PascalCase
useSomething.ts      → camelCase for hooks
api.ts               → camelCase for service files
authStore.ts         → camelCase for stores
```

### TypeScript

- All component props must be typed with an interface or `type`.
- No `any` types unless absolutely unavoidable (and add a `// eslint-disable` comment explaining why).
- All API response types must mirror the Java DTOs in `src/types/index.ts`.

---

## Adding a New API Endpoint

1. **Backend:** Add to appropriate controller in the relevant service.
2. **Config Server:** If new env vars are needed, add to the service's config YAML.
3. **Frontend service:** Add function to `src/services/api.ts`.
4. **TypeScript types:** Update `src/types/index.ts` if new entity types.
5. **Postman collection:** Add to `docs/SV-Logics-API.postman_collection.json`.
6. **README:** Update the API table in `README.md`.

---

## Database Migration Guidelines

### Creating a New Migration

```sql
-- File: V4__add_course_rating.sql
-- Always use IF NOT EXISTS to make migrations idempotent

CREATE TABLE IF NOT EXISTS course_ratings (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    course_id   UUID NOT NULL,
    user_id     UUID NOT NULL,
    rating      SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    review      TEXT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (course_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_course_ratings_course ON course_ratings(course_id);
```

### Rules

- **Never** modify a migration file that has been run in any environment.
- New changes = new file with the next version number.
- Always test migration locally before PR: `./mvnw flyway:migrate`
- Rollback plan must be documented in the PR description.

---

## Testing Guidelines

### Backend

```bash
# Unit tests
./mvnw test

# Integration tests (requires Docker for Testcontainers)
./mvnw verify -Pfull-tests

# Run a specific test
./mvnw test -Dtest=AuthIntegrationTest
```

**Test rules:**
- Unit tests (service layer): Mock repositories with Mockito
- Integration tests: Use `@SpringBootTest` with Testcontainers (Postgres)
- Every new endpoint needs at least 1 happy-path test and 1 error-path test

### Frontend

```bash
# Type check (fast)
npm run typecheck

# Build (verifies no bundler errors)
npm run build
```

---

## Code Review Checklist

**Before submitting PR:**
- [ ] TypeScript: `npm run build` passes with 0 errors
- [ ] Java: `./mvnw verify` passes
- [ ] New endpoints have Swagger `@Operation` annotations
- [ ] New Flyway migrations follow naming convention `V{n}__description.sql`
- [ ] No secrets or credentials committed
- [ ] `console.log` debug statements removed
- [ ] New env vars added to `.env.example`
- [ ] README / docs updated if user-facing change

**Reviewer checks:**
- [ ] Logic is correct and handles edge cases
- [ ] Error cases return appropriate HTTP status codes
- [ ] Database queries use indexes (check EXPLAIN for new queries)
- [ ] No N+1 queries introduced
- [ ] Cross-service calls use `X-Internal-Secret` for internal endpoints
