---
name: incheky-backend
description: Implement or modify Incheky Java and Spring Boot backend features while preserving the repository's layered architecture, conventions, persistence behavior and session-based authentication.
---

# Incheky Backend Development

## When to use
Use for changes to Java code, Spring MVC controllers, services, repositories, entities, DTOs, MapStruct mappers, validation, exception handling, file uploads or backend configuration.

## Required reconnaissance
- Read the target class and its neighboring implementation before editing.
- Trace the full request path: controller → service interface → implementation → repository/mapper/entity as applicable.
- Search for analogous features and reuse their established conventions.
- Inspect relevant tests and configuration. Do not assume a class, method or property exists based only on its name.

## Implementation rules
- Keep controllers thin; put business rules in service implementations.
- Preserve interfaces and dependency-injection patterns already used in the module.
- Use constructor injection (the project commonly uses Lombok `@RequiredArgsConstructor`) consistently with nearby classes.
- Use request and response DTOs, Jakarta validation and existing mapper patterns.
- Preserve established response types, HTTP status codes and exception conventions.
- Use `BigDecimal` for monetary values. Do not use floating-point types for money.
- Respect existing pagination and filtering conventions when changing list endpoints.
- Keep transaction boundaries explicit and consistent with the operation.
- Avoid eager relationship loading, recursive JSON serialization and accidental N+1 queries; inspect actual mappings before changing fetch or cascade settings.
- Do not duplicate an existing service method or create parallel abstractions without a concrete need.

## Authentication and authorization
- Approved target: JWT bearer authentication with Spring Security for protected REST API requests. The migration is not implemented merely because this decision is documented.
- Re-check the actual branch. The historical baseline uses HttpSession/JSESSIONID and usuarioLogueado; preserve that live behavior until the coordinated migration phase explicitly replaces it.
- For every security task, load .github/skills/incheky-security/SKILL.md and complete the required Plan/decision record before implementation.
- Controllers and services must use Spring Security's authenticated principal abstractions after migration, not direct HttpSession access.
- Preserve standard login, NFC login, registration, current-user and logout semantics unless the approved contract changes them.
- Enforce active-user status, role/permission checks and branch/sucursal scope on the backend.
- Never store or log bearer tokens, refresh tokens, passwords, Authorization headers, cookies or signing secrets.
- Do not weaken authentication or authorization to make an endpoint or test pass.
## Uploads and filesystem
- Follow the existing configured upload directory and product-image subdirectory.
- Validate file type and filename/path handling; never trust a client-provided path.
- Avoid deleting an old file before the database transaction commits. Preserve existing after-commit cleanup patterns.
- Do not expose server filesystem paths in API responses or logs.

## Verification
- Add or update tests for changed business rules and endpoint behavior.
- Run the narrowest relevant Maven tests, then a Maven package/verification command using the repository's wrapper when available.
- Report test/build output honestly, including skipped tests or environment blockers.

## Completion report
Summarize behavior changed, files touched, tests/commands run, results and any frontend/API compatibility implications.
