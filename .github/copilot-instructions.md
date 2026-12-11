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

## API and session behavior
- Existing API routes use the `/api` prefix.
- Authentication currently uses servlet `HttpSession`; the login flow stores `usuarioLogueado` in the session. Do not silently replace this with JWT, Spring Security, token storage or a different session contract.
- Preserve response shapes, status codes, validation and cookie/session behavior unless the task explicitly changes the API contract.
- For a change to an endpoint or DTO, check the Angular repository's corresponding consumer when access is available. If it is not available, identify the frontend compatibility risk instead of assuming it.

## Planned Spring Security integration
- Spring Security is planned, but its architecture and migration scope must be explicitly decided before implementation.
- Do not assume JWT, stateless authentication or OAuth2. Preserve the current `HttpSession`/`JSESSIONID` contract until an approved implementation changes it.
- Before security work, inspect actual dependencies, authentication code, session behavior, user/role model, CORS, CSRF, cookies, endpoint authorization and tests.
- Use the `incheky-security` Skill in `.github/skills/incheky-security/SKILL.md` for security design, implementation, review and migration.
- Coordinate any API/authentication change with `ZadkielIPN/InchekyAngular` and the Android client where affected. The backend is authoritative for authorization.
- Never disable CSRF or weaken CORS/authorization as a workaround. Test anonymous, authenticated, forbidden and session-expiration behavior.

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
