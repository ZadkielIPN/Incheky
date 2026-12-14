CREATE TABLE IF NOT EXISTS movimientos_inventario (
    id bigint NOT NULL AUTO_INCREMENT,
    fecha datetime(6) NOT NULL,
    tipo varchar(20) NOT NULL,
    cantidad int NOT NULL,
    stock_resultante int NULL,
    costo_unitario decimal(12,6) NULL,
    referencia_tipo varchar(30) NULL,
    referencia_id bigint NULL,
    motivo varchar(255) NULL,
    producto_id bigint NOT NULL,
    sucursal_id bigint NULL,
    usuario_id bigint NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_movimientos_inventario_tipo
        CHECK (tipo IN ('COMPRA','VENTA','DEVOLUCION','AJUSTE','CADUCADO')),
    CONSTRAINT fk_movimientos_inventario_producto
        FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT fk_movimientos_inventario_sucursal
        FOREIGN KEY (sucursal_id) REFERENCES sucursales (id),
    CONSTRAINT fk_movimientos_inventario_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB;

CREATE INDEX idx_movimientos_inventario_producto_fecha
    ON movimientos_inventario (producto_id, fecha);
CREATE INDEX idx_movimientos_inventario_sucursal_fecha
    ON movimientos_inventario (sucursal_id, fecha);
CREATE INDEX idx_movimientos_inventario_referencia
    ON movimientos_inventario (referencia_tipo, referencia_id);

INSERT INTO movimientos_inventario
    (fecha, tipo, cantidad, costo_unitario, referencia_tipo, referencia_id,
     motivo, producto_id, sucursal_id, usuario_id)
SELECT
    da.fecha,
    'COMPRA',
    detalle.cantidad,
    detalle.costo_unitario,
    'ABASTECIMIENTO',
    da.id,
    NULL,
    detalle.producto_id,
    da.sucursal_id,
    NULL
FROM abastecimientos da
JOIN detalles_abastecimiento detalle ON detalle.abastecimiento_id = da.id;

INSERT INTO movimientos_inventario
    (fecha, tipo, cantidad, costo_unitario, referencia_tipo, referencia_id,
     motivo, producto_id, sucursal_id, usuario_id)
SELECT
    venta.fecha,
    'VENTA',
    -detalle.cantidad,
    detalle.costo_unitario,
    'VENTA',
    venta.id,
    NULL,
    detalle.producto_id,
    venta.sucursal_id,
    NULL
FROM ventas venta
JOIN detalles_venta detalle ON detalle.venta_id = venta.id;
