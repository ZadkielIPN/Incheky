---
name: incheky-api-contract
description: Change or review Incheky REST endpoints and shared request/response contracts across the Spring Boot backend and Angular frontend.
---

# Incheky API Contract

## When to use
Use for endpoint paths, HTTP methods, request/response DTOs, validation, pagination, error responses, authentication/session behavior, file uploads or any backend change consumed by Angular or Android.

## Contract-first workflow
1. Locate the backend controller mapping and exact method signature.
2. Inspect request DTOs, response DTOs, validation annotations, service behavior and actual status codes.
3. Search frontend consumers, models and services for the endpoint and payload shape.
4. Check Android consumers when the endpoint is used by the mobile client.
5. Write down the before/after contract and compatibility impact before editing.

## Rules
- Treat URL, HTTP method, query parameters, request body, multipart part names, response JSON shape, status codes and cookie behavior as one contract.
- Do not rename fields, enum values, routes or multipart keys without updating every known client and documenting compatibility.
- Preserve pagination conventions, including page numbering and response metadata.
- For multipart endpoints, verify exact part names and content types on both sides. Do not manually set a multipart Content-Type boundary in browser clients.
- Preserve the existing session cookie behavior unless an approved security migration changes it. The Angular app currently sends requests with `withCredentials: true`; backend authentication has used `HttpSession`.
- Do not store credentials or session secrets in frontend source.
- Distinguish a missing resource (404), unauthenticated request (401), forbidden action (403), validation failure (400/422 according to established behavior) and server error.
- Do not silently turn a protected endpoint public or redirect every 401 without checking existing UX and auth flows.
- Keep OpenAPI documentation aligned with actual behavior when the project has an applicable configuration.

## Authentication contract and JWT migration
- Approved target: Spring Security validating JWT bearer access tokens for protected REST API requests, with stateless access-token authentication after the coordinated cutover.
- This is the target architecture, not the current runtime contract. Verify the implementation and generated OpenAPI on the target branch. Until the backend migration is implemented and released, the existing HttpSession/JSESSIONID behavior remains the compatibility baseline.
- Before implementation, review .github/skills/incheky-security/SKILL.md and the client Skills in Angular and Android.
- Do not invent login, refresh, logout or current-user endpoint paths, payloads, cookies or status codes. Preserve existing endpoints where practical and document any changes explicitly.
- The backend Plan must define access-token claims/validation, refresh-token rotation and revocation, key management, disabled-user behavior, CORS, browser cookie/CSRF strategy and Android secure storage.
- Never store access or refresh tokens in Angular localStorage/sessionStorage. Do not store Android refresh tokens in plaintext preferences.
- Coordinate Bearer Authorization headers, refresh behavior, 401/403 semantics, logout, standard/NFC login and Android release compatibility.
- Update OpenAPI security schemes only when the implementation really enforces them. Document refresh-cookie/CSRF behavior where applicable.
- Backend authorization is mandatory; frontend route guards and role-based visibility are not security boundaries.
## Cross-repository coordination
- The backend repository is `ZadkielIPN/Incheky`; the Angular client is `ZadkielIPN/InchekyAngular`.
- Make coordinated changes in separate, clearly scoped commits/branches when both repositories need edits.
- If only one repository is accessible, do not claim the other side was updated. Provide the exact client impact and files that need coordination.
- Check Android compatibility for shared endpoint changes when relevant.

## Completion report
Include the endpoint, method, request/response changes, status/auth implications, clients checked, and tests run.
