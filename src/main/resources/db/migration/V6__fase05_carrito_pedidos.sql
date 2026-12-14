CREATE TABLE carritos (
    id bigint NOT NULL AUTO_INCREMENT,
    cliente_id bigint NOT NULL,
    fecha_actualizacion datetime(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_carritos_cliente UNIQUE (cliente_id),
    CONSTRAINT fk_carritos_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id)
) ENGINE=InnoDB;

CREATE TABLE detalles_carrito (
    id bigint NOT NULL AUTO_INCREMENT,
    carrito_id bigint NOT NULL,
    producto_id bigint NOT NULL,
    cantidad int NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_detalle_carrito_producto UNIQUE (carrito_id, producto_id),
    CONSTRAINT fk_detalles_carrito_carrito FOREIGN KEY (carrito_id) REFERENCES carritos (id),
    CONSTRAINT fk_detalles_carrito_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT ck_detalles_carrito_cantidad CHECK (cantidad >= 1)
) ENGINE=InnoDB;

CREATE TABLE pedidos (
    id bigint NOT NULL AUTO_INCREMENT,
    cliente_id bigint NOT NULL,
    sucursal_id bigint NOT NULL,
    confirmacion_key varchar(64) NOT NULL,
    estado enum ('PENDIENTE_PAGO','CANCELADO','EXPIRADO') NOT NULL,
    fecha_creacion datetime(6) NOT NULL,
    fecha_actualizacion datetime(6) NOT NULL,
    expires_at datetime(6) NOT NULL,
    subtotal decimal(10,2) NOT NULL,
    descuento_promociones decimal(10,2) NOT NULL,
    descuento_lealtad decimal(10,2) NOT NULL,
    descuento_puntos decimal(10,2) NOT NULL,
    impuesto_importe decimal(10,2) NOT NULL,
    total decimal(10,2) NOT NULL,
    puntos_utilizados int NOT NULL,
    puntos_ganados int NOT NULL,
    version bigint NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_pedidos_cliente_confirmacion UNIQUE (cliente_id, confirmacion_key),
    CONSTRAINT fk_pedidos_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id),
    CONSTRAINT fk_pedidos_sucursal FOREIGN KEY (sucursal_id) REFERENCES sucursales (id),
    CONSTRAINT ck_pedidos_puntos_utilizados CHECK (puntos_utilizados >= 0),
    CONSTRAINT ck_pedidos_puntos_ganados CHECK (puntos_ganados >= 0)
) ENGINE=InnoDB;

CREATE TABLE detalles_pedido (
    id bigint NOT NULL AUTO_INCREMENT,
    pedido_id bigint NOT NULL,
    producto_id bigint NOT NULL,
    cantidad int NOT NULL,
    precio_unitario decimal(10,2) NOT NULL,
    porcentaje_descuento decimal(5,2) NOT NULL,
    descuento_importe decimal(10,2) NOT NULL,
    impuesto_importe decimal(10,2) NOT NULL,
    subtotal decimal(10,2) NOT NULL,
    total decimal(10,2) NOT NULL,
    promocion_id bigint NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_detalle_pedido_producto UNIQUE (pedido_id, producto_id),
    CONSTRAINT fk_detalles_pedido_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id),
    CONSTRAINT fk_detalles_pedido_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT fk_detalles_pedido_promocion FOREIGN KEY (promocion_id) REFERENCES promociones (id),
    CONSTRAINT ck_detalles_pedido_cantidad CHECK (cantidad >= 1)
) ENGINE=InnoDB;

CREATE TABLE reservas_stock (
    id bigint NOT NULL AUTO_INCREMENT,
    pedido_id bigint NOT NULL,
    producto_id bigint NOT NULL,
    cantidad int NOT NULL,
    expires_at datetime(6) NOT NULL,
    liberada boolean NOT NULL DEFAULT false,
    fecha_creacion datetime(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_reservas_pedido_producto UNIQUE (pedido_id, producto_id),
    CONSTRAINT fk_reservas_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id),
    CONSTRAINT fk_reservas_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT ck_reservas_cantidad CHECK (cantidad >= 1)
) ENGINE=InnoDB;

CREATE TABLE transiciones_pedido (
    id bigint NOT NULL AUTO_INCREMENT,
    pedido_id bigint NOT NULL,
    estado_anterior enum ('PENDIENTE_PAGO','CANCELADO','EXPIRADO') NULL,
    estado_nuevo enum ('PENDIENTE_PAGO','CANCELADO','EXPIRADO') NOT NULL,
    fecha datetime(6) NOT NULL,
    usuario_id bigint NULL,
    motivo varchar(250) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_transiciones_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id),
    CONSTRAINT fk_transiciones_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB;

CREATE INDEX idx_pedidos_cliente_estado_fecha
    ON pedidos (cliente_id, estado, fecha_creacion);
CREATE INDEX idx_pedidos_expiracion
    ON pedidos (estado, expires_at);
CREATE INDEX idx_reservas_expiracion
    ON reservas_stock (liberada, expires_at);
