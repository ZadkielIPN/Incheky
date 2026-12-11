-- Activar todos los usuarios que tengan NULL
UPDATE usuarios
SET activo = b'1'
WHERE activo IS NULL;

-- Establecer activo como obligatorio y con valor predeterminado 1
ALTER TABLE usuarios
    MODIFY COLUMN activo BIT(1) NOT NULL DEFAULT b'1';

-- Verificar que no queden usuarios sin estado
SELECT COUNT(*) AS usuarios_sin_estado
FROM usuarios
WHERE activo IS NULL;

-- Comprobar los estados de todos los usuarios
SELECT activo, COUNT(*) AS cantidad
FROM usuarios
GROUP BY activo;