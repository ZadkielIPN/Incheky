# Fase 01 - Fundamentos, configuracion y modelo de datos

Estado: pendiente de revision. Los criterios tecnicos locales se verificaron en un entorno desechable de MySQL 8.4. Esta fase no representa aprobacion de despliegue en Azure Flexible Server.

## Cambios implementados

- Flyway activado con Spring Boot starter y modulo MySQL.
- JPA cambiado de `ddl-auto=update` a `ddl-auto=validate`.
- Perfiles `local`, `ci` y `production` separados.
- Migracion `V1__baseline.sql` y migracion `V2__preparar_sucursales.sql`.
- Entidad `Sucursal` preparada sin endpoints ni seleccion multi-sucursal.
- Relaciones internas preparadas en usuarios, productos, abastecimientos, ventas y gastos.
- Configuracion Spring Security de compatibilidad que conserva el mecanismo existente y expone OpenAPI/Swagger sin JWT.
- Script de rollback para la relacion de sucursal.

## Evidencia de validacion

### Entorno desechable

- Motor: MySQL 8.4.9.
- Puerto local exclusivo: `3308`.
- Base exclusiva: `incheky_phase01_test`.
- La base fue creada vacia, destruida/recreada y no uso `incheky_db`.

### Migraciones

- Primera ejecucion: `V1__baseline.sql` aplicada.
- Segunda ejecucion: `V2__preparar_sucursales.sql` aplicada.
- Resultado: 2 migraciones aplicadas, esquema en version 2.
- Reinicio posterior: Flyway valido 2 migraciones y reporto `Schema is up to date`.
- Se creo una sucursal default `Sucursal principal`, activa.

### JPA

- Perfil `ci` activo.
- JPA inicializo EntityManagerFactory con `ddl-auto=validate`.
- No hubo errores de tabla o entidad faltante durante el arranque repetido.

### Suite completa

Comando ejecutado:

```powershell
.\mvnw.cmd --offline --batch-mode --no-transfer-progress clean verify
```

Resultado: 65 pruebas, 0 fallos, 0 errores, 0 omitidas.

### OpenAPI

- Exportacion exitosa desde `GET /v3/api-docs`.
- Redocly valida el documento como valido.
- Resultado: 71 advertencias de metadatos/4XX, 0 errores.
- No se actualizo ningun contrato HTTP ni se introdujo JWT.

### CI equivalente

- El workflow `backend-ci.yml` usa MySQL 8.4 efimero.
- El workflow `openapi-contract.yml` usa MySQL 8.4 efimero y exporta OpenAPI.
- La verificacion local cubrio Maven y Redocly con el motor y perfil desechables equivalentes.
- No se disparo un workflow remoto ni se afirmo un resultado de GitHub Actions que no haya sido observado.

### Rollback

El script se ejecuto sobre una segunda base desechable clonada desde el estado migrado.

- Tabla `sucursales`: ausente.
- Columnas `sucursal_id`: 0.
- Registro Flyway de la version 2: 0.

## Perfiles

| Perfil | JPA | Flyway | Uso |
|---|---|---|---|
| Por defecto | validate | habilitado, clean deshabilitado | Base comun |
| local | validate | habilitado | Desarrollo local |
| ci | validate | habilitado, clean deshabilitado | GitHub Actions/pruebas |
| production | validate | habilitado, clean deshabilitado | Despliegue Azure |

No se versionaron contrasenas ni claves privadas. Los secretos reales deben seguir fuera del repositorio.

## Rollback

`scripts/rollback-fase-01-sucursal.sql` revierte las FK y columnas de sucursal, elimina la sucursal default y elimina el registro SQL de V2 del historial Flyway.

Procedimiento obligatorio:

1. Crear respaldo y detener el despliegue nuevo.
2. Confirmar que no existen datos o flujos nuevos dependientes de `sucursal_id`.
3. Desplegar primero la revision anterior del backend.
4. Ejecutar el script de rollback sobre la base controlada.
5. Verificar que JPA `validate`, Flyway y las APIs regresen al estado previo.

No ejecutar el script ni migraciones sobre Flexible Server sin autorizacion y evidencia administrativa.

## Criterios objetivos de aceptacion

- [x] Migraciones ejecutadas desde una base vacia.
- [x] Flyway valido 2 migraciones.
- [x] Reinicio valida el esquema y la historia sin nuevas migraciones.
- [x] JPA usa `ddl-auto=validate`.
- [x] JPA inicializa correctamente contra MySQL 8.4.
- [x] Suite completa satisfactoria: 65/65.
- [x] OpenAPI exportado y validado con 0 errores.
- [x] Perfiles local, ci y production coherentes.
- [x] No se modificaron `incheky_db`, Azure ni datos existentes.
- [x] Rollback documentado y coherente con V2.
- [ ] Se confirma la topologia Azure, backups y restauracion administrativamente.
- [ ] Se aprueba el despliegue de las migraciones sobre Flexible Server.
- [ ] Se ejecuta la restauracion probada en una copia controlada.
- [ ] Se revisa el funcionamiento de Angular/Android si cambia el contrato, no requerido por esta fase.

## Problemas pendientes

- Falta acceso/evidencia administrativa de Azure Flexible Server, VM, respaldos y restauracion.
- Las 71 advertencias de Redocly no son errores; incluyen licencia/metadata y respuestas 4XX faltantes.
- El arranque con credenciales reales de correo no fue probado y la validacion CI usa un placeholder, como ya estaba definido.
- La configuracion de sucursal prepara una sucursal default, pero no activa ni expone operacion multi-sucursal.

## Puerta de salida

Los criterios técnicos locales están cumplidos. La fase permanece pendiente de revision/aprobacion mientras Azure, backups, restauracion y despliegue controlado no tengan evidencia externa.
