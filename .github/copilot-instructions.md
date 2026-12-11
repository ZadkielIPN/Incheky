# Incheky Backend — Copilot Instructions

These instructions apply to all work in this repository.

## Project identity
- This repository is the Java/Spring Boot backend for Incheky.
- Java package root: `org.handel.incheki`.
- Build system: Maven; use the checked-in `pom.xml` and Maven Wrapper if present as the source of truth.
- Persistence uses Spring Data JPA and MySQL. MapStruct and Lombok are used in the existing codebase.

## Mandatory workflow
1. Inspect the relevant controller, service interface and implementation, repository, DTOs, mapper, entity, exception handling and tests before editing.
2. Trace callers and dependencies. Search for existing implementations before adding classes or methods.
3. State the intended change and likely affected files before a broad or cross-cutting edit.
4. Make the smallest coherent change. Preserve existing conventions unless the task explicitly asks for a migration.
5. Run focused tests, then the relevant Maven verification/build. Report commands and actual results; never claim a test passed if it was not run.
6. Review the final diff for unrelated changes, secrets, generated files and accidental configuration changes.

## Architecture
- Follow the existing separation of controller, service, service implementation, repository, model/entity, DTO, mapper and exception responsibilities.
- Controllers handle HTTP mapping, request validation and response status; business rules belong in services.
- Use request/response DTOs at API boundaries. Do not expose JPA entities directly unless an established endpoint explicitly does so.
- Reuse existing mappers and exception conventions. Do not introduce a second mapping or error-handling pattern without a clear reason.
- Keep transaction boundaries in service-layer operations and choose read-only transactions for read paths where consistent with surrounding code.

## API and authentication behavior
- Existing API routes use the /api prefix.
- Approved target: Spring Security with JWT bearer access tokens and stateless authentication for protected REST API calls.
- This target is not yet the live contract. The current implementation historically uses HttpSession/JSESSIONID and usuarioLogueado; preserve it until the coordinated migration is implemented, tested and released.
- Do not invent token endpoints or payloads. The backend and generated OpenAPI are authoritative.
- Check Angular and Android consumers for every authentication/API change.

## JWT and Spring Security direction
- JWT is the approved target, not an instruction to implement it without a reviewed plan.
- Load .github/skills/incheky-security/SKILL.md and complete its Plan/decision record before implementation.
- The Plan must compare a first-party issuer in the existing monolith with Spring Authorization Server against actual installed versions and requirements.
- It must define access-token validation, refresh rotation/revocation, signing keys/rotation, disabled-user behavior, roles, branch/sucursal scope, Angular browser transport (including current Azure origins, SameSite, CORS and CSRF), Android Keystore storage and rollout for older Android versions.
- Use Spring Security OAuth2 Resource Server JWT support to validate bearer access tokens if compatible with the approved design. Do not add microservices solely for JWT.
- Preserve the current HttpSession flow until the coordinated cutover is approved and client compatibility is addressed.
- Never log or commit passwords, access/refresh tokens, Authorization headers, cookies, private keys or production secrets. Never weaken CSRF, CORS or authorization as a workaround.

## Persistence and files
- Inspect entity relationships, cascade settings, fetch behavior, constraints and repository queries before changing persistence.
- Do not rename tables/columns, change identifiers, delete data, or introduce schema migrations without explicit authorization and a migration/rollback plan.
- Product images are stored on the server under the configured upload directory in a `productos` subdirectory. Preserve filename/path safety and transaction-aware cleanup behavior.
- Never commit credentials, connection strings containing secrets, private keys, production data or uploaded user files.

## Safety and scope
- Do not run destructive SQL, production migrations, deployment commands, force pushes or data cleanup without explicit approval.
- Do not alter Azure/VM configuration, environment values, workflow secrets or deployment targets as incidental cleanup.
- Do not add dependencies or change Java/Spring versions unless required and justified.
- Do not create commits, push branches or open/merge pull requests unless explicitly requested.

## Skills
Load the relevant skill in `.github/skills/` for backend implementation, database changes, API contract changes, code review, testing, Git identity or security work.


## Coordinación de los tres clientes
- Backend: https://github.com/ZadkielIPN/Incheky (master).
- Angular: https://github.com/ZadkielIPN/InchekyAngular (master).
- Android: https://github.com/ZadkielIPN/InchekyAndroid (main).
- Para cambios de API/autenticación, inspecciona también los consumidores Angular y Android cuando tengas acceso. Las Skills no se sincronizan entre repositorios automáticamente.
- Sigue `CROSS_CLIENT_COORDINATION.md` y la Skill `incheky-api-contract`; no afirmes compatibilidad de un cliente que no hayas inspeccionado.
- OpenAPI debe reflejar la implementación real. No inventes una especificación ni supongas que existe un archivo estático compartido.
