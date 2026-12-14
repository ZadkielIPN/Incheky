-- Rollback de V2__preparar_sucursales.sql.
-- Revisar conteos y respaldos antes de ejecutar.
-- Esta reversión elimina las relaciones preparadas y puede retirar el alcance
-- de sucursal registrado para datos existentes.
-- Antes de ejecutar: respaldar la base y verificar que no existan operaciones
-- nuevas que dependan de sucursal_id. Después de ejecutar, eliminar únicamente
-- el registro de V2 en flyway_schema_history si la reversión se acepta en el
-- mismo despliegue controlado.

ALTER TABLE gastos DROP FOREIGN KEY fk_gastos_sucursal;
ALTER TABLE gastos DROP COLUMN sucursal_id;

ALTER TABLE ventas DROP FOREIGN KEY fk_ventas_sucursal;
ALTER TABLE ventas DROP COLUMN sucursal_id;

ALTER TABLE abastecimientos DROP FOREIGN KEY fk_abastecimientos_sucursal;
ALTER TABLE abastecimientos DROP COLUMN sucursal_id;

ALTER TABLE productos DROP FOREIGN KEY fk_productos_sucursal;
ALTER TABLE productos DROP COLUMN sucursal_id;

ALTER TABLE usuarios DROP FOREIGN KEY fk_usuarios_sucursal;
ALTER TABLE usuarios DROP COLUMN sucursal_id;

DROP TABLE sucursales;

DELETE FROM flyway_schema_history
WHERE type = 'SQL'
  AND version = '2'
  AND description = 'preparar sucursales';
