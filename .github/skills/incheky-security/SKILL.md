---
name: incheky-security
description: Use when designing, implementing, reviewing, testing, or migrating authentication and authorization in the Incheky Spring Boot backend, including the planned Spring Security integration.
---

# Incheky Security

## Objective

Protect Incheky's backend while preserving compatibility with its existing clients and API contract. This Skill covers the current session-based baseline and the planned Spring Security adoption. It does not authorize an authentication migration by itself.

## Current verified baseline to re-check

The application has historically used servlet `HttpSession` and the `usuarioLogueado` session attribute. Login, NFC login, registration, current-user and logout behavior are part of the existing API contract. Angular sends credentialed requests and relies on the `JSESSIONID` cookie.

Before every security change, inspect the current branch's:
- `pom.xml` and resolved Spring Boot/Spring Security versions.
- Authentication controller and session creation/invalidation logic.
- User, role and permission model, password handling and existing authorization checks.
- MVC configuration, CORS settings, filters/interceptors and exception handling.
- Controllers and endpoints consumed by Angular and Android.
- Existing security and integration tests.

Do not assume Spring Security is already configured. Do not assume JWT, OAuth2, stateless sessions or any particular security architecture has been selected.

## Migration guardrails

- Treat Spring Security adoption as a deliberate, staged migration with an explicit scope and approved compatibility plan.
- Do not silently replace `HttpSession`, rename login/logout endpoints, change response DTOs, alter status codes or change cookie semantics.
- Do not add JWT, bearer-token refresh, OAuth2 or stateless configuration unless the requested design explicitly selects it and all affected clients are addressed.
- Preserve working login methods, including NFC login, unless their migration is specifically in scope.
- Do not make protected endpoints public to simplify migration or tests.
- Do not disable CSRF globally as a workaround. Choose and document a CSRF strategy appropriate to the actual browser/session architecture.
- Do not broaden CORS origins or enable credentialed cross-origin access indiscriminately.
- Never log passwords, session IDs, cookies, authorization headers, tokens or other secrets.

## Spring Security design review

When Spring Security is introduced, evaluate and document each of the following based on the actual requirements and installed framework version:

1. **Filter chain:** explicit `SecurityFilterChain` configuration, request matchers, ordering and a deny-by-default approach where practical.
2. **Authentication integration:** how existing users and password verification become an `Authentication`; use a suitable `UserDetailsService` or custom provider only when it fits the current domain model.
3. **Password storage:** use a supported adaptive `PasswordEncoder`; plan any legacy password migration safely. Never store plaintext passwords or invent a silent credential conversion.
4. **Session policy:** session creation, fixation protection, concurrent sessions if required, expiration, invalidation and logout cleanup. Preserve the session contract unless an approved API migration says otherwise.
5. **CSRF:** determine how the Angular browser client obtains and submits the CSRF token for state-changing requests. Exemptions must be narrowly justified; do not assume that CORS replaces CSRF protection.
6. **CORS and cookies:** allow only configured trusted origins; verify credential support, preflight behavior and cookie attributes (`Secure`, `HttpOnly`, `SameSite`, path and domain) in the deployed topology.
7. **Authorization:** define the mapping from Incheky roles/permissions to granted authorities. Enforce authorization server-side at request and, where appropriate, method/service boundaries. Do not trust client-supplied role values.
8. **HTTP behavior:** deliberately preserve or version login, logout, unauthenticated (401), forbidden (403), validation and session-expiration responses. Avoid redirecting API clients to HTML login pages unless explicitly required.
9. **Error handling and observability:** return safe, consistent API errors; do not leak implementation details or secrets in logs and responses.
10. **Documentation:** keep OpenAPI security schemes and endpoint descriptions aligned with the real mechanism; never document JWT or cookie auth speculatively.

## Cross-client contract

The backend is authoritative for authentication and authorization. For every security-related API change:
- Inspect the Angular repository `ZadkielIPN/InchekyAngular`, especially its API interceptor, `AuthService`, guards, environment configuration and tests, when repository access is available.
- Check the Android client when it consumes affected endpoints or session behavior.
- Record client impact for `withCredentials`, cookie handling, CSRF headers, login/logout, current-user lookup, 401/403 handling and session expiration.
- Coordinate backend and client changes explicitly. If a client repository is unavailable, state that it was not verified; do not claim cross-repository compatibility.
- Frontend guards and hidden controls are UX only. Every protected backend operation must independently authorize the authenticated principal.

## Testing requirements

Add or update tests for the actual security design, including as applicable:
- Anonymous access to public and protected endpoints.
- Authenticated access with valid and invalid credentials.
- Role/authority allowed and denied cases (401 versus 403).
- Login, logout, session invalidation and expiration.
- CSRF enforcement for state-changing requests.
- CORS preflight and credential behavior.
- Existing NFC and standard login compatibility.
- Regression tests for API response bodies and status codes.
- Integration tests that exercise the configured filter chain, not only mocked service methods.

Never weaken production security configuration just to make tests pass. Use isolated test configuration and clearly document any test-only overrides.

## Implementation workflow

1. Establish the current authentication and authorization behavior from code and tests.
2. Write down the proposed target behavior and API/client compatibility impact.
3. Identify dependencies, configuration, controllers, services and tests that will change.
4. Implement the smallest coherent stage; avoid mixing unrelated endpoint or domain refactors.
5. Verify with focused tests and the project's Maven build.
6. Review the diff for exposed secrets, permissive matchers, accidental public endpoints, disabled CSRF, broad CORS and changed API semantics.
7. Report what is implemented, what remains planned and what each client must change.

## Non-goals unless explicitly requested

This Skill alone does not authorize:
- Implementing Spring Security immediately.
- Migrating session authentication to JWT or another token scheme.
- Replacing the user/role data model.
- Changing production CORS, cookie, TLS, proxy or deployment settings.
- Rotating credentials, modifying user passwords or changing production data.
