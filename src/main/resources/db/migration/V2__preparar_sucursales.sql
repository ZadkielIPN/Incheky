CREATE TABLE IF NOT EXISTS sucursales (
    id bigint NOT NULL AUTO_INCREMENT,
    nombre varchar(150) NOT NULL,
    activa bit NOT NULL DEFAULT b'1',
    PRIMARY KEY (id),
    CONSTRAINT uk_sucursales_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

INSERT INTO sucursales (id, nombre, activa)
VALUES (1, 'Sucursal principal', b'1')
ON DUPLICATE KEY UPDATE activa = b'1';

ALTER TABLE usuarios
    ADD COLUMN sucursal_id bigint NULL,
    ADD CONSTRAINT fk_usuarios_sucursal FOREIGN KEY (sucursal_id) REFERENCES sucursales (id);

ALTER TABLE productos
    ADD COLUMN sucursal_id bigint NULL,
    ADD CONSTRAINT fk_productos_sucursal FOREIGN KEY (sucursal_id) REFERENCES sucursales (id);

ALTER TABLE abastecimientos
    ADD COLUMN sucursal_id bigint NULL,
    ADD CONSTRAINT fk_abastecimientos_sucursal FOREIGN KEY (sucursal_id) REFERENCES sucursales (id);

ALTER TABLE ventas
    ADD COLUMN sucursal_id bigint NULL,
    ADD CONSTRAINT fk_ventas_sucursal FOREIGN KEY (sucursal_id) REFERENCES sucursales (id);

ALTER TABLE gastos
    ADD COLUMN sucursal_id bigint NULL,
    ADD CONSTRAINT fk_gastos_sucursal FOREIGN KEY (sucursal_id) REFERENCES sucursales (id);

UPDATE usuarios SET sucursal_id = 1 WHERE sucursal_id IS NULL;
UPDATE productos SET sucursal_id = 1 WHERE sucursal_id IS NULL;
UPDATE abastecimientos SET sucursal_id = 1 WHERE sucursal_id IS NULL;
UPDATE ventas SET sucursal_id = 1 WHERE sucursal_id IS NULL;
UPDATE gastos SET sucursal_id = 1 WHERE sucursal_id IS NULL;
