-- Rollback of Fase 02 refresh-token persistence.
-- Execute only on a controlled disposable database after application rollback.

DROP TABLE IF EXISTS refresh_tokens;

DELETE FROM flyway_schema_history
WHERE version = '3';
