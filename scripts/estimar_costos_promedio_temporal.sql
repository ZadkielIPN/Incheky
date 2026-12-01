START TRANSACTION;

UPDATE productos
SET costo_promedio = precio
WHERE (costo_promedio IS NULL OR costo_promedio = 0)
  AND precio > 0;

SELECT ROW_COUNT() AS productos_actualizados;

COMMIT;

SELECT id, nombre, precio, stock, costo_promedio
FROM productos
WHERE costo_promedio IS NULL
   OR costo_promedio = 0
   OR precio = 0
ORDER BY id;
