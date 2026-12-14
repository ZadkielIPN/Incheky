# Incheky — Coordinación entre clientes

Este repositorio forma parte del sistema Incheky junto con:

- Backend Spring Boot (Java): https://github.com/ZadkielIPN/Incheky — rama `master`.
- Frontend Angular: https://github.com/ZadkielIPN/InchekyAngular — rama `master`.
- Cliente Android: https://github.com/ZadkielIPN/InchekyAndroid — rama `main`.

## Fuente de verdad
El backend define y valida el contrato HTTP, los DTOs, reglas de negocio, roles, permisos y comportamiento de sesión. Angular y Android son consumidores y no deben redefinir reglas del servidor. Los modelos de cliente no sustituyen los DTOs ni las pruebas del backend.

## Cambios que requieren coordinación
Coordina los tres repositorios cuando se modifique alguno de estos elementos:
- rutas, métodos HTTP, parámetros, nombres JSON, enums, paginación o códigos de respuesta;
- login, registro, cierre de sesión, sesión actual, cookies, CSRF, CORS, roles o permisos;
- uploads, downloads, nombres multipart, formatos de archivos;
- reglas de precios, promociones, puntos, inventario o ventas que afecten la presentación/solicitud del cliente.

## Procedimiento
1. Inspeccionar la implementación backend real y documentar contrato actual.
2. Localizar consumidores y pruebas en Angular y Android.
3. Describir compatibilidad hacia atrás y archivos afectados antes de editar.
4. Actualizar cada repositorio afectado en ramas/PRs claramente identificados.
5. Añadir pruebas de regresión en cada cliente y pruebas backend adecuadas.
6. Verificar builds y tests disponibles. Declarar explícitamente lo que no se ejecutó.
7. No afirmar que las Skills se comunican automáticamente: Copilot debe tener acceso a cada repositorio o se deben suministrar los archivos relevantes.

## Autenticación

La arquitectura objetivo aprobada es JWT bearer access tokens validados por Spring Security. El backend actual acepta bearer JWT y conserva autenticación HTTP de compatibilidad mediante JSESSIONID; esto no significa que la migración coordinada de Angular y Android haya concluido.

- Backend es la fuente de verdad para token issuer, claims, validación, refresh, rotación, revocación, logout, roles/permisos, ámbito de sucursal y respuestas 401/403.
- Planifica la Fase 02 con `/planificar-fase` y revisa `docs/architecture/ADR-001-jwt-authentication.md` antes de implementar la migración.
- Angular mantiene access tokens en memoria y su refresh transport debe resolver dominios Azure, BFF/dominios same-site o cookie HttpOnly/Secure, SameSite, CORS y CSRF.
- Android usa Bearer tokens y protege refresh credentials con Android Keystore. No copies en Android la estrategia de cookies del navegador.
- Conserva login estándar y NFC, usuarios inactivos, roles/permisos y restricciones por sucursal.
- Diseña rollout/rollback para versiones Android instaladas que todavía usen JSESSIONID. No retires compatibilidad anterior antes de criterios de adopción definidos.
- Actualiza cada repositorio afectado en cambios separados y consume el OpenAPI generado real.
- La Fase 04 requiere verificación de correo para cuentas de comprador nuevas, enlaces de recuperación de contraseña y respuesta genérica de registro/recuperación. Registro ya no devuelve una sesión autenticada; coordina ese cambio en ambos clientes antes de desplegar el backend.
- Las solicitudes de verificación y recuperación conservan protección CSRF. El cliente web debe obtener el token en `/api/auth/csrf` y enviar el valor de `XSRF-TOKEN` en `X-XSRF-TOKEN`; no desactives CSRF para simplificar el flujo.

## Cambios no compatibles
No renombrar ni eliminar campos/endpoints, cambiar status codes, permisos o comportamiento de sesión sin:
- identificar todos los consumidores;
- actualizar clientes en la misma iniciativa;
- documentar la estrategia de transición;
- incluir pruebas de contrato/regresión.

## Contrato OpenAPI
La documentación Swagger/OpenAPI del backend debe reflejar el comportamiento implementado. Cuando se formalice un archivo OpenAPI versionado, debe generarse o validarse desde la implementación real (por ejemplo, endpoint springdoc), revisarse en PR y consumirse como contrato por ambos clientes. No mantener a mano una especificación divergente ni inventar endpoints. Esta guía no afirma que ya exista una especificación estática compartida.

## CI
Los workflows de cada repositorio deben ejecutar sus propias pruebas/builds. Una verificación cruzada de contratos puede añadirse después de establecer una especificación OpenAPI estable y versionada. No bloquear despliegues con verificaciones inexistentes o ficticias.


## Roadmap por fases y flujo de entrega

El roadmap completo está en docs/roadmap/PLAN-MAESTRO-INCHEKY.md. Las copias de los tres repositorios deben mantenerse idénticas. Todas las fases están pendientes de auditoría hasta contrastarlas con el código.

Usa los tres prompts reutilizables de .github/prompts/:
- /planificar-fase: Plan mode, inspección y propuesta de una fase; no cambia archivos.
- /implementar-fase: Agent mode, implementa únicamente el plan aprobado.
- /auditar-fase: revisión de solo lectura antes de integrar.

No crear un prompt por fase. El identificador y alcance se toman del roadmap.

### Ramas, CI y despliegue

- Backend y Angular: ramas feature y PR hacia master. Android: rama feature y PR hacia main.
- CI de backend y Angular valida pushes a ramas de trabajo y Pull Requests; esas validaciones no despliegan.
- Azure App Service y Azure Static Web Apps solo reciben despliegues automáticos después de un push a master tras el merge.
- Los cambios solo de documentación, Skills, instrucciones o prompts se excluyen de workflows de despliegue. No se excluyen de la validación de PR.
- No deshabilitar Actions por fase ni ejecutar despliegues desde ramas feature.
- Agrupar cambios de fase en un commit coherente por repositorio, no un commit por archivo.
