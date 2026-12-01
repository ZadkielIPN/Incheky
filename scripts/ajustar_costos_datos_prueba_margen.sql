DROP TEMPORARY TABLE IF EXISTS costos_estimados_venta_prueba;

CREATE TEMPORARY TABLE costos_estimados_venta_prueba AS
SELECT
    d.id AS detalle_id,
    v.total AS venta_total,
    totales.subtotal_lineas_venta
FROM detalles_venta AS d
JOIN ventas AS v ON v.id = d.venta_id
JOIN (
    SELECT venta_id, SUM(total) AS subtotal_lineas_venta
    FROM detalles_venta
    GROUP BY venta_id
) AS totales ON totales.venta_id = d.venta_id;

START TRANSACTION;

UPDATE productos
SET costo_promedio = ROUND(precio * 0.80, 6)
WHERE precio > 0;

UPDATE detalles_venta AS d
JOIN costos_estimados_venta_prueba AS e ON e.detalle_id = d.id
SET d.costo_unitario = ROUND(
        (e.venta_total * 0.80 * d.total / NULLIF(e.subtotal_lineas_venta, 0))
        / d.cantidad,
        6
    )
WHERE e.venta_total > 0
  AND e.subtotal_lineas_venta > 0;

COMMIT;

DROP TEMPORARY TABLE IF EXISTS costos_estimados_venta_prueba;

SELECT id, nombre, precio, costo_promedio, stock
FROM productos
ORDER BY id;

SELECT
    v.id AS venta_id,
    v.total AS ingresos_netos,
    ROUND(SUM(d.costo_unitario * d.cantidad), 2) AS costo_estimado,
    ROUND(v.total - SUM(d.costo_unitario * d.cantidad), 2) AS utilidad_bruta_estimada
FROM ventas AS v
JOIN detalles_venta AS d ON d.venta_id = v.id
GROUP BY v.id, v.total
ORDER BY v.id;
