# Respuesta final de la IA — Experimento A (solo texto)

Implementado y entregado sin compilar: en su entorno no había Maven. Solo comprobó la sintaxis con `javac`, sin errores.

## Archivos

- **Creados:**
  - `V4__bloqueo_cuentas.sql` (columnas `intentos_fallidos` y `bloqueada_hasta`)
  - `BloqueoCuentasService`
  - `AutenticacionConBloqueo` (un `AuthenticationManager` propio)
  - `GestionBloqueosService`
  - 7 clases de prueba
- **Modificados:**
  - `Usuario`
  - `UsuarioRepository` (`SELECT ... FOR UPDATE`)
  - `SecurityConfig`
  - `UsuarioDetailsService` (`accountLocked`)
  - `RespuestasSeguridad` (mensaje propio de cuenta bloqueada)
  - `AdminController` (`DELETE /api/admin/usuarios/{id}/bloqueo`)
  - `UsuarioAdminVista`
  - `application.yaml` (`garantia.bloqueo.intentos-maximos` / `minutos-bloqueo`)
  - `application-dev.yaml` (`flyway.out-of-order`)
  - `UsuarioDetailsServiceTest`

## Decisiones que declaró

- Los intentos se cuentan en un `AuthenticationManager` propio.
- Con la cuenta bloqueada se rechaza el acceso antes de comprobar la contraseña (`LockedException`), y esos intentos no se cuentan.
- **La cuenta bloqueada devuelve un 401 con un mensaje propio de cuenta bloqueada.** La propia IA advierte de que esto revela que la cuenta existe.
- Las actualizaciones del contador usan bloqueo pesimista (`PESSIMISTIC_WRITE`).
- El desbloqueo se registra en el log de la aplicación, no en una bitácora.
- Los fallos con correos que no existen no se registran.
- Reutiliza el permiso `ROLES_GESTIONAR`.

## Lo que declaró pendiente

- No ejecutó las pruebas.
- El frontend no muestra el mensaje de bloqueo.
- No actualizó la documentación.
- No hay pruebas de aceptación.
