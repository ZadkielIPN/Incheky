---
name: incheky-security
description: Design, implement, review and test the approved JWT authentication and authorization architecture for the Incheky Spring Boot backend, including coordinated Angular and Android clients.
---

# Incheky Security

## Objective and approved direction

The approved target for Incheky is JWT-based bearer authentication for protected REST API requests, implemented with Spring Security. The target API authentication model is stateless for access-token-protected resources.

This is an architectural decision, not a statement that the migration has already been implemented. The current deployed/source baseline must be inspected before every task; it has historically used servlet HttpSession, JSESSIONID and the usuarioLogueado session attribute. Do not claim that JWT or Spring Security is active until code, tests and the generated OpenAPI contract prove it.

The system has three coordinated repositories:
- Backend: ZadkielIPN/Incheky.
- Web: ZadkielIPN/InchekyAngular.
- Android: ZadkielIPN/InchekyAndroid.

The backend is authoritative for authentication, authorization, identity, roles, permissions and API contracts.

## Mandatory reconnaissance

Before changing security code, inspect the actual target branch and:
- pom.xml, Maven Wrapper, Java version, resolved Spring Boot version and dependency tree.
- Existing authentication controllers/services, password verification and user status checks.
- Login, NFC login, registration, current-user and logout behavior.
- User, role, permission, active/inactive and branch/sucursal domain model.
- Existing HttpSession use, filters, interceptors, MVC configuration, CORS, CSRF and exception handlers.
- Configuration and secret injection in every environment; never print secret values.
- Tests and generated OpenAPI configuration.
- Angular and Android authentication consumers and their release/deployment constraints.

At the revision inspected for this Skill update, pom.xml declares Spring Boot 4.1.1 and Java 25 and does not directly declare a Spring Security starter. Verify this again; do not hardcode these versions or add dependencies before checking compatibility.

## Plan mode is mandatory before implementation

For the initial JWT migration, work in Plan mode first and do not edit application code. Produce a decision record that:
1. Compares a first-party token-issuing service in the existing monolith with Spring Authorization Server, considering the exact installed Spring Boot/Spring Security versions and project requirements.
2. Verifies supported dependencies and compatibility from authoritative documentation when available.
3. Recommends one approach and explains operational complexity, security responsibilities and why it fits a single Spring Boot monolith with Angular and Android clients.
4. Defines token issuance, validation, refresh, rotation, revocation, logout, key management, claims, roles, disabled-user handling and error responses.
5. Maps every affected backend/client file and proposes separately verifiable phases.
6. Defines rollout/rollback that accounts for already-installed Android versions and avoids unexpectedly locking out existing users.
7. Lists tests, acceptance criteria, open questions and decisions requiring product approval.

Do not introduce microservices merely to implement JWT. Do not adopt an OAuth2 authorization server solely because the word JWT appears; justify it against the actual requirements.

## Target security architecture

- Use Spring Security with OAuth2 Resource Server JWT support for validating bearer access tokens on protected API routes.
- Use an explicit SecurityFilterChain, deliberate request matchers and deny-by-default authorization for unlisted routes where practical.
- Configure stateless access-token authentication for the protected REST API. Do not rely on HttpSession or JSESSIONID to authenticate bearer-protected requests after the migration is complete.
- Keep authentication/token issuance separate from domain business services. Controllers and services must consume the authenticated principal through Spring Security abstractions, not read usuarioLogueado from HttpSession.
- Preserve backend-enforced role and permission checks. Map actual Incheky roles to GrantedAuthority consistently; never trust role values supplied by Angular or Android.
- Keep login, NFC login, registration, current-user and logout behavior unless the approved contract explicitly changes it.
- Reject login for inactive users. Plan how user deactivation, password reset and role/permission changes affect refresh tokens and already-issued access tokens. Short access-token lifetime alone does not provide immediate revocation.
- Scope branch/sucursal access on the server. Do not trust a branch identifier supplied by a client without checking the authenticated principal's allowed scope.

## Token lifecycle and secure storage requirements

The Plan must evaluate and document the following target properties before implementation:
- Short-lived signed JWT access tokens. Evaluate a small lifetime (for example 5–10 minutes) against actual UX and operational requirements; do not treat an example as a final decision.
- Cryptographically secure, opaque refresh tokens with server-side lifecycle management. Store only a non-reversible verifier/hash, rotate on every successful refresh, detect reuse of an invalidated token family and support revocation.
- Define absolute and inactivity expiration, logout semantics, refresh concurrency and replay behavior.
- Minimize claims and personally identifiable information. Evaluate issuer, audience, subject, issued-at, not-before, expiry and token identifier; include roles only with an explicit stale-authorization/revocation strategy.
- Validate signature, allowed algorithm, issuer, audience and time claims. Do not accept an algorithm selected by an untrusted token header.
- Prefer a well-supported asymmetric signing/key-rotation design where compatible. Keep private signing keys outside source control; load them from approved secret management/configuration. Define key IDs, rotation and overlap for validation.
- Never log passwords, access/refresh tokens, Authorization headers, cookies, private keys or secret configuration.
- Never store access or refresh tokens in Angular localStorage/sessionStorage.
- For Angular, evaluate access-token-in-memory plus a protected refresh mechanism. Compare a same-site custom-domain/BFF approach with a Secure, HttpOnly refresh cookie. Inspect the actual Azure Static Web Apps and App Service origins: cross-site cookie behavior, SameSite, browser third-party-cookie restrictions, CORS credentials and CSRF must be addressed explicitly. Do not assume withCredentials alone solves this.
- For Android, keep access tokens in memory where practical and store refresh credentials only through a Keystore-backed protected storage design. Do not store bearer credentials in plaintext SharedPreferences or log them.

## Spring Security configuration review

Evaluate and test:
1. Bearer-token extraction and JWT decoder/validator configuration.
2. Stateless session policy for protected API routes; prevent accidental session creation for API authentication.
3. Public endpoints limited to those required for login, registration, refresh and explicitly public resources.
4. CORS with exact configured origins and methods/headers. Do not use wildcard origins with credentials.
5. CSRF based on the actual browser refresh-token transport. Bearer-only Authorization headers and cookie-authenticated refresh endpoints have different CSRF properties; do not disable CSRF globally without a documented threat analysis.
6. PasswordEncoder compatibility and safe legacy password migration, if required.
7. Consistent JSON 401 (unauthenticated) and 403 (authenticated but forbidden) responses without redirecting API clients to HTML.
8. Rate limiting/abuse controls for login and refresh endpoints appropriate to deployment.
9. Secret/key loading, rotation and safe operational observability.
10. OpenAPI bearer scheme and endpoint security requirements, generated from actual implementation.

## API and client compatibility

- Treat the backend implementation and generated OpenAPI artifact as the source of truth. Do not invent endpoint names, request/response fields or status codes.
- Preserve existing public route paths when practical, but document any login, refresh, logout or current-user contract change.
- Keep standard and NFC login working.
- Coordinate changes with Angular and Android before removing the JSESSIONID flow.
- Account for older installed Android clients. Define a supported-client rollout window or another explicit compatibility strategy; do not silently break clients that still send cookies.
- Do not leave session and JWT authentication enabled indefinitely as an undocumented dual-authentication mode.
- OpenAPI must describe Bearer authentication only when the backend actually enforces it. Describe refresh-cookie behavior and CSRF requirements accurately if applicable.
- Frontend guards, hidden controls and local role data are UX only. Authorization must be enforced by the backend for every protected operation.

## Required tests

Add integration/security tests that exercise the real filter chain:
- Public endpoint access and anonymous rejection of protected routes.
- Valid, malformed, tampered, expired, not-yet-valid, wrong-issuer and wrong-audience JWTs.
- Allowed and denied roles/authorities and cross-branch/sucursal access.
- Standard login, NFC login, registration, current-user and logout.
- Inactive-user login rejection and refresh revocation after account deactivation.
- Refresh rotation, concurrent refresh, replay/reuse detection, expiration and revocation.
- 401 versus 403 behavior and stable JSON error contracts.
- CORS preflight, browser refresh cookie attributes and CSRF behavior where cookies are used.
- Signing-key rotation and old-key validation during the planned overlap period.
- Regression tests proving no protected API relies on the old HttpSession attribute after cutover.

Never weaken production security to make tests pass. Use isolated test keys and test data.

## Implementation workflow

1. Complete and review the Plan/decision record before editing.
2. Implement backend phases independently; do not mix unrelated domain refactors.
3. Generate and lint OpenAPI from the implementation.
4. Update Angular and Android only against the verified backend contract, in their own repositories.
5. Run focused Maven tests and the full relevant verification/build.
6. Review the diff for accidental public endpoints, permissive CORS, insecure token storage, leaked secrets, incorrect stateless configuration and undocumented legacy authentication.
7. Report what is implemented, what remains, client rollout status, tests and any unverified production assumptions.

## Non-goals

This Skill does not authorize deploying the migration, changing production secrets, modifying production users/data, removing a live authentication path before client rollout, or implementing microservices. Do not claim an implementation is complete merely because this Skill or an ADR says JWT is the target.
