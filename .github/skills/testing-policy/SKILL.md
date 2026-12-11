---
name: testing-policy
description: Plan and run focused automated tests for Incheky backend changes and report verification accurately.
---

# Incheky Testing Policy

## When to use
Use when implementing a feature, fixing a bug, changing business rules, persistence, API behavior or refactoring code.

## Test strategy
- Inspect the existing test framework, naming conventions, fixtures and test utilities before creating tests.
- Add tests at the narrowest useful layer: unit tests for business rules, MVC tests for HTTP contracts, repository/integration tests for persistence behavior.
- Cover normal behavior, boundary conditions, invalid input, missing resources and relevant failure paths.
- For session-protected endpoints, test both authenticated and unauthenticated behavior where applicable.
- For uploads, cover absent files, invalid content types and replacement/cleanup behavior without relying on unsafe real paths.
- For monetary and inventory calculations, test rounding, precision, zero values and relevant transaction cases.

## Running tests
- Prefer the Maven Wrapper if present; otherwise use the repository's documented Maven command.
- Run focused tests first, then the broader test suite or package verification when practical.
- Do not skip tests merely to obtain a green build unless the user explicitly requests it; if skipped, state why.
- Do not connect tests to production databases or services. Use isolated test configuration and safe fixtures.
- Do not modify tests to merely match incorrect implementation behavior.

## Reporting
List exact commands, pass/fail counts when available, skipped tests and environment blockers. Distinguish tests actually executed from tests merely added or recommended.
