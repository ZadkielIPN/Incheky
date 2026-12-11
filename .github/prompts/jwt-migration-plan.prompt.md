---
mode: plan
description: Produce the approved, evidence-based implementation plan for Incheky's JWT authentication migration. Do not edit application code.
---

# Plan: Incheky JWT authentication migration

Act as the security architect and senior engineer for the existing Incheky system. This task is **Plan-only**. Do not edit code, dependencies, configuration, SQL, CI/CD, secrets, production resources or client files. Do not create commits or deploy anything.

## Decisions and scope

- Read `docs/architecture/ADR-001-jwt-authentication.md` first. JWT bearer authentication is the approved target; token-issuer implementation choice remains open for this Plan.
- Read `.github/skills/incheky-security/SKILL.md`, `.github/skills/incheky-backend/SKILL.md` and `.github/skills/incheky-api-contract/SKILL.md`.
- Inspect `ZadkielIPN/InchekyAngular` and `ZadkielIPN/InchekyAndroid` at their current default branches. Read their Copilot instructions, relevant Skills and `CROSS_CLIENT_COORDINATION.md`. If a repository or file is inaccessible, say so; do not infer that it was inspected.
- Preserve standard login, NFC login, registration, current-user, logout, inactive-user checks, existing roles/permissions and branch/sucursal restrictions.
- Do not introduce microservices solely for JWT. Do not implement during this task.

## Required repository inspection

Inspect actual code rather than relying on documentation alone:

### Backend
- Current branch and working tree context if available; `pom.xml`, Maven Wrapper, Java version, Spring Boot and resolved dependency versions.
- Authentication controller/services, password verification, user status/active flag, NFC flow, `HttpSession`/`usuarioLogueado` dependencies.
- User/role/permission model, branch/sucursal authorization and any use of principal/session state in controllers/services.
- Existing filters/interceptors, MVC config, CORS, CSRF, exception handling, tests and Springdoc/OpenAPI configuration.
- Runtime configuration and Azure deployment topology as documented in the repository. Never print secret values.

### Angular
- `AuthService`, functional HTTP interceptors, guards, signals/state, login/NFC forms and current-user/logout flows.
- Current API origin and Azure Static Web Apps/App Service origins.
- Current credentialed requests, CORS assumptions, test coverage and how current user/display data is persisted.
- Recommend a browser refresh architecture only after reasoning about same-site origins, BFF/custom-domain option, HttpOnly/Secure cookies, SameSite, browser third-party-cookie limits and CSRF. Never recommend token storage in localStorage/sessionStorage.

### Android
- Retrofit/OkHttp construction, interceptors, `SessionCookieJar`, `BuildConfig.API_BASE_URL`, SharedPreferences usage and login/NFC/current-user/logout flows.
- Determine how app versions already installed could continue to authenticate during a backend cutover.
- Propose Keystore-backed protected storage for refresh credentials; do not place raw tokens in ordinary SharedPreferences or logs.

## Mandatory technical comparison

Compare and recommend one token-issuance architecture for this project:

1. A first-party token-issuing component in the existing Spring Boot monolith using Spring Security's supported `JwtEncoder`/Nimbus facilities, with OAuth2 Resource Server JWT support validating bearer access tokens.
2. Spring Authorization Server, including whether OAuth2/OIDC capabilities, client registration, public-client support, refresh-token behavior and operational overhead are justified by Incheky's actual client requirements.

Use authoritative, current Spring Boot/Spring Security documentation for the exact installed versions and supported starter/dependencies. Do not assume version compatibility from old tutorials. Clearly distinguish the Resource Server validation role from the Authorization Server/token-issuance role. Spring Security Resource Server does not itself create a login or token-issuance endpoint.

Also evaluate whether the backend should be the sole issuer for the monolith or whether a separately hosted authorization service is justified. Do not propose microservices by default.

## Required target design

Produce a coherent proposal covering:
- Access JWT lifetime (5–10 minutes is only an initial candidate; justify the final recommendation).
- Opaque refresh token design, secure server-side hash/verifier storage, rotation, replay/reuse detection, family revocation, logout and concurrency.
- Claims and validation: allowed signing algorithm, issuer, audience, subject, exp, nbf, iat and jti where appropriate; avoid unnecessary personal data and stale authorization claims.
- Asymmetric key management, secret storage, key IDs, rotation and overlap.
- Inactive accounts, password reset, role/permission changes and how already-issued access tokens are invalidated or allowed to expire.
- Backend stateless bearer authentication, principal abstraction, request matchers, deny-by-default policy, 401/403 JSON behavior, rate limiting/abuse protection and security tests.
- Browser-specific Angular refresh transport, exact Azure origin topology, CORS and CSRF.
- Android Bearer interceptor, Keystore-backed refresh storage, single-flight refresh and old-app compatibility.
- OpenAPI security schemes that reflect only implemented behavior.

## Required phases

Propose small, sequential phases with:
- Goal and explicit scope.
- Exact files/classes likely affected (only after inspecting them).
- Dependencies and migration ordering.
- Tests and commands to run.
- Acceptance criteria.
- Rollback/compatibility risk.
- Explicit exit gate before the next phase.

At minimum consider:
1. Baseline inventory and architecture decision.
2. Backend Spring Security foundation and authentication principal migration.
3. Token issuance and validation plus refresh lifecycle.
4. Backend authorization, NFC and inactive-user regression.
5. OpenAPI generation and backend contract tests.
6. Angular implementation.
7. Android implementation and staged rollout.
8. Cross-client integration, production-readiness review and retirement of legacy session authentication.

Do not assume every phase needs a separate release; explain the safest order and release gates.

## Deliverable format

Return a decision-ready plan in Spanish with:
1. Verified current-state findings (separate facts from assumptions).
2. Comparison table of the two issuer approaches and a recommendation.
3. Target architecture and token lifecycle.
4. Cross-client contract proposal.
5. Phase-by-phase implementation matrix.
6. Security and compatibility risks.
7. Tests, CI gates, rollout and rollback plan.
8. Open questions that truly require a product decision.

Finish with the exact first implementation phase to execute after the Plan is reviewed. Do not modify files or start implementation.
