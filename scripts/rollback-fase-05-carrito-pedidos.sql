-- Rollback de V6. Ejecutar solo contra una copia controlada y despues de confirmar
-- que no existen pedidos/reservas activos que deban conservarse.

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS transiciones_pedido;
DROP TABLE IF EXISTS reservas_stock;
DROP TABLE IF EXISTS detalles_pedido;
DROP TABLE IF EXISTS pedidos;
DROP TABLE IF EXISTS detalles_carrito;
DROP TABLE IF EXISTS carritos;
SET FOREIGN_KEY_CHECKS = 1;

DELETE FROM flyway_schema_history WHERE version = '6';
