# ADR-001: JWT bearer authentication for Incheky

- **Status:** Accepted as the target architecture; implementation pending.
- **Date:** 2026-12-11
- **Decision owners:** Incheky product/client decision and project owner.
- **Scope:** Spring Boot backend, Angular web client and Android client.

## Context

Incheky currently has a legacy authentication flow based on servlet `HttpSession`, the `JSESSIONID` cookie and the `usuarioLogueado` session attribute. Angular sends credentialed requests; Android has documented an OkHttp cookie jar. Spring Security and JWT are not yet proven to be implemented in the current runtime. The backend POM revision inspected for this decision declares Spring Boot 4.1.1 and Java 25; re-check the current branch before choosing dependencies.

The product/client decision is to adopt JWT for protected API access. This decision must be implemented consistently across backend, Angular and Android and must preserve standard login, NFC login, user activation checks, roles/permissions and branch/sucursal authorization.

## Decision

1. Use **Spring Security** to secure the REST API.
2. Use **JWT bearer access tokens** for protected API requests. Spring Security OAuth2 Resource Server JWT support is the preferred validation mechanism, subject to verifying exact compatibility with the resolved Spring Boot/Spring Security versions.
3. Use a short-lived access token. A 5–10 minute lifetime is an initial candidate for the design review, not a final value until refresh UX, risks and deployment constraints are evaluated.
4. Use an opaque, cryptographically random refresh token with server-side lifecycle tracking. Persist only a secure verifier/hash, rotate on every successful refresh, revoke on logout, detect reuse of invalidated token families, and define expiration/replay behavior.
5. Keep authentication/token lifecycle concerns separate from domain business logic. Controllers and services must rely on the authenticated principal and Spring Security abstractions, not read `HttpSession` directly after cutover.
6. Keep authorization authoritative in the backend. The backend maps actual Incheky roles/permissions to authorities and enforces branch/sucursal scope. Client-provided role or branch values are never sufficient authorization evidence.
7. Keep the access-token API stateless after the coordinated cutover. Do not mistake this for stateless refresh handling: a revocable refresh-token lifecycle requires server-side state.
8. Keep signing keys outside source control. Evaluate an asymmetric signing approach, public-key validation, key IDs and planned key rotation. Validate the allowed algorithm, signature, issuer, audience and time claims.
9. Do not put credentials or tokens in logs or source control.

## Client-specific requirements

### Angular

- Keep access tokens in memory; never put access/refresh credentials in `localStorage` or `sessionStorage`.
- Before choosing refresh transport, inspect the actual Azure Static Web Apps and App Service origins. Evaluate same-site custom domains/BFF against an `HttpOnly; Secure` refresh cookie, SameSite behavior, browser third-party-cookie restrictions, CORS and CSRF.
- If refresh relies on a cookie, define and test explicit CSRF protection. CORS is not CSRF protection.
- Attach Bearer tokens only to the configured backend origin. Use single-flight refresh and bounded retries; distinguish 401 from 403.

### Android

- Send access tokens in `Authorization: Bearer` only to the configured API origin.
- Keep access tokens in memory where practical. Protect refresh credentials with Android Keystore-backed storage; do not store plaintext tokens in ordinary SharedPreferences.
- Coordinate refresh concurrency, token rotation, logout/revocation and behavior when the device is offline.
- Plan compatibility and rollback for already-installed Android versions that still use `JSESSIONID`.

## Decision still required by the implementation Plan

This ADR selects JWT bearer authentication as the target protocol but does **not** yet select how tokens are issued. In Plan mode, compare:

- A first-party token-issuing component in the existing Spring Boot monolith using supported Spring Security `JwtEncoder`/Nimbus facilities, with OAuth2 Resource Server validating access tokens.
- Spring Authorization Server as a dedicated authorization-server capability, potentially hosted in the existing deployment only if technically and operationally justified.

Compare exact compatibility, OAuth2/OIDC requirements, client types, NFC/login behavior, security responsibilities, revocation, operational overhead, migration cost and supportability. Do not add microservices merely to issue JWTs. Spring Security Resource Server validates JWTs but does not by itself provide a login/token-issuance endpoint; the Plan must assign that responsibility explicitly.

## Rollout and compatibility

- Do not remove the working session path merely because this ADR is accepted.
- Define a staged rollout with a migration window for Angular and installed Android clients, explicit rollback criteria and a clear date/condition for retiring session authentication.
- Avoid a permanent undocumented dual-authentication mode.
- Update the backend-generated OpenAPI contract only after implementation and tests enforce the Bearer scheme and actual login/refresh/logout contracts.
- Do not deploy, rotate production secrets, change production data or modify Azure settings as part of a planning-only task.

## Acceptance criteria for the design

The reviewed migration plan must cover:
- Actual dependency/version compatibility and supported token-validation facilities.
- Token issuer choice and signing/key-rotation operations.
- JWT claims and validation: issuer, audience, subject, issued-at, not-before, expiry and token ID where justified.
- Refresh rotation, revocation, reuse detection, hashing, expiry and concurrency.
- Account deactivation, password changes and role/permission changes while tokens exist.
- Standard login, NFC login, registration, current-user and logout compatibility.
- Angular browser transport, Azure origin topology, CORS and CSRF.
- Android protected storage, request interception, refresh concurrency and existing-client rollout.
- Role/permission and branch/sucursal enforcement, 401/403 semantics, tests, OpenAPI, rollout and rollback.

## References

- Spring Security OAuth2 Resource Server: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/
- Spring Security JWT support: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html
- Spring Boot OAuth2 support: https://docs.spring.io/spring-boot/reference/security/oauth2.html
- Spring Security Authorization Server: https://docs.spring.io/spring-security/reference/servlet/oauth2/authorization-server/
- OWASP Session Management Cheat Sheet (browser storage guidance): https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html
