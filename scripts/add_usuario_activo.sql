-- Ejecutar una sola vez en el esquema correcto, después de un respaldo.
-- Confirmar antes que usuarios no tenga ya la columna activo.
ALTER TABLE usuarios
    ADD COLUMN activo BIT(1) NULL;

UPDATE usuarios
SET activo = 1
WHERE activo IS NULL;

ALTER TABLE usuarios
    MODIFY COLUMN activo BIT(1) NOT NULL DEFAULT b'1';

SELECT COUNT(*) AS usuarios_sin_estado
FROM usuarios
WHERE activo IS NULL;
