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
- The current baseline uses `HttpSession` and the `usuarioLogueado` session attribute; verify the current code before relying on this description.
- Preserve login, NFC login, registration, current-user and logout semantics unless an approved task explicitly changes them.
- Never assume Spring Security or JWT is configured. Inspect dependencies, filter chains and configuration first.
- Spring Security adoption is planned. For any security design or migration task, load `.github/skills/incheky-security/SKILL.md`.
- Do not weaken authentication checks to make an endpoint or test pass. Authorization must be enforced by the backend.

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
