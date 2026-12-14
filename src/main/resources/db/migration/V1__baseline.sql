CREATE TABLE IF NOT EXISTS productos (
    id bigint NOT NULL AUTO_INCREMENT,
    activo bit NOT NULL,
    codigo_barras varchar(50) NOT NULL,
    costo_promedio decimal(12,6) NOT NULL DEFAULT 0,
    descripcion varchar(255) NOT NULL,
    fecha_caducidad date NULL,
    imagen varchar(255) NULL,
    nombre varchar(255) NOT NULL,
    peso decimal(6,2) NOT NULL,
    precio decimal(10,2) NOT NULL,
    stock int NOT NULL,
    unidad_medida enum ('CENTIMETRO','GRAMO','KILOGRAMO','LITRO','METRO','MILILITRO','PIEZA') NOT NULL,
    valoracion decimal(2,1) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_productos_codigo_barras UNIQUE (codigo_barras),
    CONSTRAINT ck_productos_stock CHECK (stock >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS promociones (
    id bigint NOT NULL AUTO_INCREMENT,
    activa bit NOT NULL,
    fecha_fin date NULL,
    fecha_inicio date NOT NULL,
    nombre varchar(100) NOT NULL,
    porcentaje_descuento decimal(5,2) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS promociones_productos (
    producto_id bigint NOT NULL,
    promocion_id bigint NOT NULL,
    PRIMARY KEY (producto_id, promocion_id),
    CONSTRAINT fk_promociones_productos_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT fk_promociones_productos_promocion FOREIGN KEY (promocion_id) REFERENCES promociones (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS proveedores (
    id bigint NOT NULL AUTO_INCREMENT,
    activo bit NOT NULL,
    direccion varchar(250) NULL,
    email varchar(150) NULL,
    nombre varchar(150) NOT NULL,
    telefono varchar(20) NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS abastecimientos (
    id bigint NOT NULL AUTO_INCREMENT,
    fecha datetime(6) NOT NULL,
    total decimal(10,2) NOT NULL,
    proveedor_id bigint NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_abastecimientos_proveedor FOREIGN KEY (proveedor_id) REFERENCES proveedores (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS detalles_abastecimiento (
    id bigint NOT NULL AUTO_INCREMENT,
    cantidad int NOT NULL,
    costo_unitario decimal(10,2) NOT NULL,
    subtotal decimal(10,2) NOT NULL,
    abastecimiento_id bigint NOT NULL,
    producto_id bigint NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_detalles_abastecimiento_abastecimiento FOREIGN KEY (abastecimiento_id) REFERENCES abastecimientos (id),
    CONSTRAINT fk_detalles_abastecimiento_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT ck_detalles_abastecimiento_cantidad CHECK (cantidad >= 1)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS usuarios (
    id bigint NOT NULL AUTO_INCREMENT,
    activo bit NOT NULL DEFAULT b'1',
    apellido varchar(255) NOT NULL,
    contrasena varchar(255) NOT NULL,
    email varchar(255) NOT NULL,
    nombre varchar(255) NOT NULL,
    rol enum ('ADMINISTRADOR','CAJERO','CLIENTE') NOT NULL,
    uid_nfc varchar(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT uk_usuarios_uid_nfc UNIQUE (uid_nfc)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS administradores (
    numero_administrador bigint NOT NULL,
    id bigint NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_administradores_numero UNIQUE (numero_administrador),
    CONSTRAINT fk_administradores_usuario FOREIGN KEY (id) REFERENCES usuarios (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cajeros (
    caja_asignada bigint NOT NULL,
    numero_empleado bigint NOT NULL,
    turno enum ('MATUTINO','NOCTURNO','VESPERTINO') NOT NULL,
    id bigint NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_cajeros_numero_empleado UNIQUE (numero_empleado),
    CONSTRAINT fk_cajeros_usuario FOREIGN KEY (id) REFERENCES usuarios (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS clientes (
    nivel_lealtad enum ('BRONCE','ORO','PLATA') NOT NULL,
    puntos int NOT NULL,
    id bigint NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_clientes_usuario FOREIGN KEY (id) REFERENCES usuarios (id),
    CONSTRAINT ck_clientes_puntos CHECK (puntos >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ventas (
    id bigint NOT NULL AUTO_INCREMENT,
    descuento decimal(10,2) NOT NULL,
    fecha datetime(6) NOT NULL,
    metodo_pago enum ('EFECTIVO','OTRO','TARJETA','TRANSFERENCIA') NOT NULL,
    puntos_ganados int NOT NULL,
    puntos_utilizados int NOT NULL,
    total decimal(10,2) NOT NULL,
    cajero_id bigint NOT NULL,
    cliente_id bigint NULL,
    efectivo_recibido decimal(10,2) NULL,
    cambio decimal(10,2) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ventas_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id),
    CONSTRAINT fk_ventas_cajero FOREIGN KEY (cajero_id) REFERENCES cajeros (id),
    CONSTRAINT ck_ventas_puntos_ganados CHECK (puntos_ganados >= 0),
    CONSTRAINT ck_ventas_puntos_utilizados CHECK (puntos_utilizados >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS detalles_venta (
    id bigint NOT NULL AUTO_INCREMENT,
    cantidad int NOT NULL,
    costo_unitario decimal(12,6) NULL,
    descuento_importe decimal(10,2) NOT NULL,
    descuento_porcentaje decimal(5,2) NOT NULL,
    impuesto_importe decimal(10,2) NOT NULL,
    precio_unitario decimal(10,2) NOT NULL,
    subtotal decimal(10,2) NOT NULL,
    total decimal(10,2) NOT NULL,
    producto_id bigint NOT NULL,
    promocion_id bigint NULL,
    venta_id bigint NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_detalle_venta_producto UNIQUE (venta_id, producto_id),
    CONSTRAINT fk_detalles_venta_venta FOREIGN KEY (venta_id) REFERENCES ventas (id),
    CONSTRAINT fk_detalles_venta_producto FOREIGN KEY (producto_id) REFERENCES productos (id),
    CONSTRAINT fk_detalles_venta_promocion FOREIGN KEY (promocion_id) REFERENCES promociones (id),
    CONSTRAINT ck_detalles_venta_cantidad CHECK (cantidad >= 1)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS gastos (
    id bigint NOT NULL AUTO_INCREMENT,
    fecha datetime(6) NOT NULL,
    categoria varchar(80) NOT NULL,
    descripcion varchar(255) NOT NULL,
    monto decimal(12,2) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;
