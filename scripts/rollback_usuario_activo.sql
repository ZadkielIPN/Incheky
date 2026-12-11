-- Este rollback elimina el estado lógico guardado. Verificar primero si hay
-- usuarios inactivos y volver a la versión anterior de la aplicación.
ALTER TABLE usuarios
    DROP COLUMN activo;
