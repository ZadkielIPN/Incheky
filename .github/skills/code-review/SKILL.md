---
name: code-review
description: Review Incheky changes for correctness, regressions, security, data integrity, maintainability and cross-client compatibility without modifying code unless asked.
---

# Incheky Code Review

## Review behavior
- Review the complete diff and relevant surrounding code. Do not review isolated snippets when repository context is available.
- Prioritize actionable defects over style preferences.
- Do not modify files during a review-only request.
- Do not report speculative concerns as confirmed bugs. Explain assumptions and uncertainty.

## Review priorities
1. **Correctness:** business rules, edge cases, null handling, validation, calculations and error paths.
2. **Security:** authentication/authorization, input validation, file path handling, sensitive data exposure, unsafe deserialization and secret leakage.
3. **Data integrity:** transaction boundaries, JPA ownership, cascade behavior, concurrent updates and destructive SQL.
4. **API compatibility:** endpoint, DTO, status, pagination, multipart and session-cookie contract changes.
5. **Reliability:** exception handling, resource cleanup, filesystem/database consistency and external-service failures.
6. **Performance:** N+1 queries, unbounded reads, unnecessary I/O and inefficient transformations.
7. **Maintainability:** duplication, naming, separation of responsibilities and consistency with established patterns.

## Finding format
For each finding include:
- Severity: Critical / High / Medium / Low.
- Exact file and line(s) when available.
- The concrete failure scenario.
- Why it matters.
- A focused remediation.

Do not invent line numbers. If no actionable findings exist, say so and mention what was not verified.

## Verification boundaries
- Separate static observations from test results.
- Do not claim security, performance or production readiness based only on a successful compile.
- Check both backend and frontend contract impact when the change crosses the API boundary.
