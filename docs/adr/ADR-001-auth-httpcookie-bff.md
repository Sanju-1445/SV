# ADR-001: httpOnly Cookie BFF Pattern for JWT Storage

**Status:** Accepted  
**Date:** 2026-07-10  
**Deciders:** SV Logics Platform Team

---

## Context

React SPAs need to authenticate with the backend. The two common patterns are:
1. Store tokens in `localStorage` / `sessionStorage` — easy but vulnerable to XSS
2. Store tokens in `httpOnly` cookies via a Backend-for-Frontend (BFF) pattern — XSS-safe but requires gateway cooperation

Our threat model prioritises XSS protection because the main website executes third-party content (embedded videos, user-generated course content) which increases XSS surface area.

## Decision

All JWT tokens (access + refresh) are stored exclusively in `httpOnly`, `Secure`, `SameSite=Strict` cookies.  
The API Gateway acts as the BFF:
- On login: auth-service returns tokens in the response body; gateway strips the body, sets cookies
- On every authenticated request: gateway reads `access_token` cookie, validates the JWT, injects `Authorization: Bearer <token>` header for downstream services
- On logout: gateway clears cookies
- The refresh flow hits `/api/v1/auth/refresh` — gateway reads the `refresh_token` cookie and forwards it as a body param to auth-service

Frontend JS code **never** sees raw token values.

## Consequences

**Positive:**
- Complete XSS immunity for token theft
- No `localStorage` token management code in frontend
- Single place (gateway) to manage token lifecycle

**Negative:**
- Tighter gateway–auth coupling; gateway must know cookie names and JWT validation logic
- CSRF must be mitigated (SameSite=Strict covers most cases; add CSRF token for state-changing requests in production)
- Slightly more complex gateway filter implementation

**Neutral:**
- Frontend determines auth state by calling `GET /api/v1/auth/me` and checking for 401

## Alternatives Considered

| Option | Pros | Cons | Reason rejected |
|--------|------|------|-----------------|
| localStorage tokens | Simplest, no gateway changes | XSS vulnerable | Security risk unacceptable |
| Access in memory + refresh in cookie | No localStorage risk | Complex frontend refresh logic, requires interceptors | Adds complexity with marginal security gain vs full cookie approach |
