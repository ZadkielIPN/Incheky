# Fase 00 - Auditoría del sistema

Estado: **completada con bloqueos de información**.

Esta auditoría contrasta el roadmap aprobado con el backend local, la rama `master` de Angular y la rama `main` de Android. No demuestra que una función esté desplegada en Azure ni que el esquema remoto coincida con JPA o con los scripts revisados.

## Resumen ejecutivo

| Estado global | Resultado |
|---|---|
| Backend | Monolito Spring Boot implementado parcialmente para operación actual. |
| Autenticación | HttpSession/JSESSIONID activo; JWT aprobado pero no implementado. |
| Compradores | Registro, perfil, roles y historial de venta existen parcialmente. |
| Catálogo e inventario | CRUD, promociones, abastecimientos, imágenes locales y costo promedio existen. |
| Pedidos web y pagos | Carrito, pedido persistido, Stripe Checkout y estados de recogida están ausentes. |
| Sucursales | No existe modelo de sucursal ni ámbito operativo. |
| Angular | Operación y comprador básicos implementados con sesión HTTP. |
| Android | Operación y autenticación Java actuales usan Retrofit/OkHttp y JSESSIONID. |
| MySQL/Azure | No se pudo comparar ni ejecutar sobre una base remota o configuración administrativa. |
| Puerta de salida | La línea base permite iniciar Fase 01, salvo obtener evidencia real de Azure y el esquema productivo antes de migraciones. |

## Inventario comprobado

### Backend

| Área | Evidencia | Clasificación |
|---|---|---|
| Plataforma | `pom.xml`: Spring Boot 4.1.1, Java 25, Maven, JPA, Validation, Actuator, Springdoc 3.1.0, Lombok y MapStruct. | Implementado |
| Arquitectura | `src/main/java/org/handel/incheki/controller`, `service`, `service/impl`, `repository`, `model`, `dtos`, `mappers` y `exceptions`. | Implementado |
| Configuración | `src/main/resources/application.yaml`, `CorsConfig`, `WebConfig`, `OpenApiConfig` y `WebExceptionHandler`. | Implementado |
| Sesión y autorización | `AuthController`, `ApiAuthorizationInterceptor`, `UsuarioSession` y `UsuarioRepository`. | Implementado; temporal |
| Usuarios y roles | `Usuario`, `Rol`, `Administrador`, `Cajero`, `Cliente`, servicios y controladores correspondientes. | Implementado |
| Estado activo/NFC | `Usuario.activo`, `uidNfc`, login NFC y scripts de estado NFC en servicios/repositorios. | Implementado |
| Catálogo e imágenes | `ProductoController`, `ProductoServiceImpl`, `Producto`, carga en `file`/`producto`, directorio configurado y `/uploads/**`. | Parcial |
| Inventario | `Abastecimiento`, `DetalleAbastecimiento`, stock, costo promedio, proveedores y movimientos. | Parcial |
| Ventas | `Venta`, `DetalleVenta`, métodos de pago, puntos, historial, ticket PDF y políticas de eliminación. | Parcial |
| Promociones/reportes/gastos | Entidades, controladores, servicios y pruebas dedicadas. | Implementado |
| Spring Security/JWT | No hay starter Security, filtro, emisor, validador, refresh ni entidades de token en el POM/código revisado. | Faltante |
| OpenAPI | `/v3/api-docs`, Swagger UI y workflow de exportación/lint; seguridad documentada como `SessionCookie/JSESSIONID`. | Implementado |
| Persistencia | JPA con `ddl-auto=update`, MySQL, `Query.sql` y scripts SQL manuales. | Parcial; defectuoso como proceso de migración |
| Sucursales | No existe entidad, relación, tabla, restricción ni filtro de sucursal. | Faltante |
| Stripe/pedidos | No existen Checkout Sessions, webhooks, entidades de pedido web, carrito ni estados de pago. | Faltante |

### Angular

Evidencia consultada en `ZadkielIPN/InchekyAngular`, rama `master`.

| Área | Evidencia | Clasificación |
|---|---|---|
| Framework | Angular moderno, componentes standalone, TypeScript, RxJS, Bootstrap y Signals. | Implementado |
| Sesión actual | `AuthService` usa `/api/auth`, `withCredentials: true` e intercambia una representación de sesión en `localStorage`. | Implementado; incompatible con objetivo JWT |
| Login/registro/perfil | Servicios, componentes de login, registro, perfil e historial. | Implementado |
| Operación web | Rutas para productos, proveedores, clientes, cajeros, administradores, promociones, ventas, abastecimientos y reportes. | Implementado |
| Guards | `authGuard` y `roleGuard` validan UX, no sustituyen autorización backend. | Implementado |
| Catálogo comprador | Componentes de catálogo y historial existen parcialmente. | Parcial |
| Carrito/pedido/Stripe | No se encontró implementación actual de carrito, checkout alojado ni confirmación por webhook. | Faltante |

### Android

Evidencia consultada en `ZadkielIPN/InchekyAndroid`, rama `main`.

| Área | Evidencia | Clasificación |
|---|---|---|
| Plataforma | Java, Gradle, Retrofit, Gson, OkHttp, arquitectura actual y Views. | Implementado |
| Sesión actual | `SessionCookieJar` guarda y reenvía JSESSIONID mediante SharedPreferences. | Implementado; deuda de seguridad |
| Autenticación | `AuthApi` expone login, registro, perfil y logout. | Implementado |
| NFC | Código y contratos de NFC presentes en el modelo actual. | Implementado; compatibilidad requiere contraste con backend |
| JWT/Keystore | No hay contrato implementado ni almacenamiento protegido de refresh. | Faltante |
| Comprador/operación | La aplicación mantiene recursos operativos y autenticación; paridad web no está probada. | Parcial |

## Matriz de brechas por fase

| Fase | Requisitos observados | Estado | Prioridad | Evidencia o bloqueante |
|---|---|---|---|---|
| 01 | Perfiles, variables, CORS, uploads, esquema y modelo multi-sucursal preparado | Implementado parcialmente | Crítica | `application.yaml`, scripts SQL, JPA y `ddl-auto=update`; falta migración versionada y evidencia Azure. |
| 02 | Spring Security/JWT, refresh, revocación, roles y transición de sesión | Faltante | Crítica | Sólo existe ADR objetivo y flujo HttpSession/JSESSIONID actual. |
| 03 | Productos, imágenes, precios, promociones, proveedores, abastecimientos e inventario | Parcial | Alta | Servicios/modelos existentes; faltan concurrencia, trazabilidad y aislamiento por sucursal probados. |
| 04 | Registro, perfil, historial y cliente activo | Parcial | Alta | No existe recuperación ni endurecimiento completo; compra invitada no existe y debe mantenerse prohibida. |
| 05 | Carrito, pedido persistido, estados, reserva e idempotencia | Faltante | Alta | Las ventas actuales son operaciones de mostrador, no ciclo web de pedidos. |
| 06 | Checkout Stripe, importe backend y webhooks idempotentes | Faltante | Alta | No existe SDK, dependencia, sesión ni entidades de pago. |
| 07 | Recogida, máquina de estados y entrega presencial | Faltante | Alta | Las ventas no tienen estados operativos ni sucursal. |
| 08 | Catálogo web, carrito, checkout y perfil Angular | Parcial | Media | Angular tiene catálogo, perfil e historial, pero no carrito/pago/recogida. |
| 09 | Administración Angular de productos, inventario, pedidos y reportes | Parcial | Media | Rutas y servicios existen; pedidos y sucursal están ausentes. |
| 10 | Retrofit/DTOs Android, NFC, JWT y compatibilidad | Parcial | Alta | JSESSIONID actual preservado; falta migración coordinada y Pruebas Android locales. |
| 11 | Correos, comprobantes y notificaciones | Parcial | Media | Hay correo/PDF; falta idempotencia y ciclo completo de eventos. |
| 12 | Seguridad, contrato, end-to-end y restauración | Faltante | Crítica | Pruebas unitarias existen, pero faltan integración completa, OpenAPI comparativo y restauración probada. |
| 13 | CI, despliegue, rollback, backups y producción | Parcial | Crítica | CI/OpenAPI existen; Azure, backups y restauraciones no fueron auditados ni ejecutados. |

## Pruebas ejecutadas

Backend local:

```text
.\mvnw.cmd --batch-mode --no-transfer-progress test
```

Resultado: 63 pruebas detectadas, 62 aprobadas y 1 error en `InchekyApplicationTests`.

- 10 pruebas de autorización/interceptor aprobadas.
- 1 prueba MVC de cliente aprobada.
- Las demás suites unitarias aprobadas.
- `InchekyApplicationTests` fue incompatible con el usuario MySQL local proporcionado: acceso denegado para `root@localhost`.
- No se afirmó una falla funcional por este resultado.

Pruebas no ejecutadas:

- Suite CI con MySQL 8.4 efímero.
- Exportación y lint Redocly ejecutados por GitHub Actions.
- Build Angular.
- Build/pruebas Android.
- Conexión a Flexible Server.
- Pruebas de despliegue, restauración y backups.

Los workflows existentes describen los comandos CI aplicables, pero no se hizo validación remota adicional de sus últimos resultados.

## Riesgos y decisiones pendientes

| Riesgo | Nivel | Acción |
|---|---|---|
| Migrar desde `ddl-auto=update` sin esquema real | Crítico | Obtener/controlar esquema remoto y diseñar migración reversible en Fase 01. |
| JWT sin implementar mientras sesión sigue activa | Alto | Mantener compatibilidad hasta plan Fase 02 aprobado. |
| Angular persiste datos de sesión en `localStorage` | Alto | Retirar sólo durante migración JWT y con estrategia de refresh aprobada. |
| Android persiste JSESSIONID en SharedPreferences | Alto | Migrar dentro de rollout junto con Keystore de refresh. |
| No existe aislamiento por sucursal | Crítico | Preparar modelo en Fase 01; no activar múltiples sucursales. |
| Falta confirmar CORS/dominios Azure reales | Alto | Revisar topología y variables en Fase 01/02 sin exponer secretos. |
| No se verificaron backups/restauración Azure | Crítico | Completar evidencia operativa antes de despliegues o cambios destructivos. |
| Scripts SQL manuales sin rastreo de versión | Alto | Inventariar, probar y reemplazar con migraciones versionadas. |
| Catálogo/imágenes requieren revisión de seguridad | Medio | Probar tipo, tamaño, nombre, ruta, permisos y limpieza en Fase 03. |
| Sin carrito/pedido/Stripe | Alto | Implementar sólo después de Fases 01-04 según el orden aprobado. |

## Dependencias y backlog recomendado

Prioridad 1:

1. Confirmar esquema MySQL real y estrategia de migraciones sin leer datos personales.
2. Diseñar configuración local/CI/productiva y revisar CORS, HTTPS, cookies y uploads.
3. Documentar modelo preparado para una sucursal.
4. Completar el Plan/decision record de JWT antes de implementar Fase 02.

Prioridad 2:

5. Consolidar catálogo, inventario, imágenes, costo promedio y trazabilidad.
6. Completar cuentas de comprador y recuperación aprobada.
7. Migrar autenticación coordinadamente entre backend, Angular y Android.

Prioridad 3:

8. Diseñar carrito y pedidos.
9. Integrar Stripe Checkout y webhooks.
10. Implementar recogida en sucursal.
11. Completar experiencias Angular/Android.

## Criterios de aceptación

- Inventario con archivos, clases, endpoints, tablas y pruebas: **cumplido**.
- Clasificación implementado/parcial/faltante/defectuoso/no aplica: **cumplido**.
- Matriz de brechas y backlog priorizado: **cumplido**.
- Riesgos, dependencias y definición de terminado: **cumplido**.
- Evidencia de backend: **cumplida**.
- Evidencia Angular/Android: **cumplida mediante ramas remotas públicas**.
- Evidencia MySQL/Azure real: **pendiente**, sin acceso administrativo ni consulta remota.
- No se inició trabajo funcional: **cumplido**.
- Cambios de código, SQL, dependencias y workflows: **ninguno**.

## Decisión

Fase 00 queda con una línea base suficiente para planificar Fase 01. El esquema Flexible Server, Azure, backups y restauraciones deben quedar como bloqueantes de información hasta obtener acceso controlado.
