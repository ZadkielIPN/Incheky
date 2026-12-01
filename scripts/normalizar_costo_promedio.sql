START TRANSACTION;

UPDATE productos
SET costo_promedio = 0.000000
WHERE costo_promedio IS NULL;

COMMIT;

ALTER TABLE productos
    MODIFY COLUMN costo_promedio DECIMAL(12, 6) NOT NULL DEFAULT 0.000000;

SELECT COUNT(*) AS productos_sin_costo_promedio
FROM productos
WHERE costo_promedio IS NULL;
