---
name: incheky-database
description: Safely inspect and change Incheky's MySQL schema, JPA entities, relationships, repositories, queries, indexes and data migration scripts.
---

# Incheky Database

## When to use
Use whenever a task changes an entity, relationship, repository query, table/column, database constraint, index, SQL script, seed data or migration.

## Before changing anything
1. Inspect the entity, repository, related entities, DTOs, mapper and service methods that read or write the data.
2. Inspect the actual schema or checked-in SQL/migration files when available. Do not infer the live schema from JPA annotations alone.
3. Determine whether the change affects existing records, API payloads, reports, inventory calculations or transaction behavior.
4. Identify a safe deployment order and rollback strategy before proposing a schema change.

## Data integrity
- Preserve existing table and column names, identifiers, nullability, defaults, unique constraints and foreign-key semantics unless explicitly authorized to change them.
- Understand owning and inverse sides of JPA relationships before editing `mappedBy`, cascade or orphan-removal behavior.
- Do not add cascade delete or orphan removal as a convenience; explain the data-loss implications first.
- Avoid destructive DDL and broad UPDATE/DELETE statements.
- Use transactions for multi-step data changes and make scripts repeatable where practical.
- For existing production data, prefer additive, backward-compatible changes and staged migrations.
- Never assume `ddl-auto=update` is a substitute for a reviewed migration plan.
- Do not fabricate test or production records. Clearly label sample data.

## Incheky domain cautions
- Treat inventory, purchases/abastecimientos, sales/ventas, sale details, promotions and average cost as connected business data.
- Before changing stock or average-cost calculations, trace every write path and the business rule used by purchasing and sales operations.
- Use precise decimal types for prices, quantities and costs as the domain requires; avoid Java `float`/`double` for currency.
- Check historical records and reports before changing how calculated values are stored or derived.
- Do not update real Azure data or execute SQL against a remote database without explicit authorization.

## SQL review checklist
- Confirm the target database/schema and affected row set.
- Preview affected rows with a SELECT.
- Check null handling, rounding, duplicate matches and foreign-key effects.
- Use a transaction where supported; define rollback steps.
- Verify row counts and representative values after execution.
- Never include passwords, tokens or private connection details in scripts or output.

## Verification
Add repository/service tests for query and persistence behavior where practical. If a live database is unavailable, say so and distinguish static review from executed integration tests.
