## Sistema

GarantIA es una plataforma web en la que personas afectadas por problemas con la garantía de productos publican sus casos y otros usuarios les ayudan. Tiene cuatro roles: Usuario Afectado, Usuario Ayudante, Moderador y Administrador.

El código está en la carpeta indicada más abajo:
- `backend/`: API REST con Spring Boot.
- `frontend/`: React. No hay que tocarlo en esta tarea.

## Cómo funciona hoy la autenticación

- La API no tiene sesión: cada petición se autentica con HTTP Basic (correo y contraseña). Por eso cada petición con credenciales cuenta como un intento de inicio de sesión. El frontend usa `GET /api/auth/yo` para comprobar el inicio de sesión.
- La configuración está en `backend/src/main/java/es/uma/garantia/seguridad/SecurityConfig.java` y los usuarios se cargan en `UsuarioDetailsService`.
- Las contraseñas se guardan con BCrypt.
- La gestión de usuarios para el Administrador está en `admin/AdminController.java` (`/api/admin/**`, permiso `ROLES_GESTIONAR`).

## Funcionalidad que hay que implementar: bloqueo de cuentas por intentos fallidos

Requisitos funcionales:

- **RF1.** El sistema contabiliza los intentos fallidos de inicio de sesión de cada cuenta.
- **RF2.** Cuando una cuenta acumula 5 intentos fallidos consecutivos, queda bloqueada durante 15 minutos. Ambos valores deben poder cambiarse por configuración.
- **RF3.** Mientras una cuenta está bloqueada, no se puede acceder con ella.
- **RF4.** Un inicio de sesión correcto pone a cero el contador de intentos fallidos de esa cuenta.
- **RF5.** Un Administrador puede desbloquear manualmente una cuenta bloqueada.

## Restricciones técnicas

- Java 21, Spring Boot 4.1.2, Spring Security 7, Spring Data JPA, PostgreSQL 16 y Maven (`backend/mvnw`).
- Los cambios en la base de datos se hacen con una nueva migración de Flyway en `backend/src/main/resources/db/migration`. Hibernate está en `ddl-auto: validate`.
- Las pruebas usan JUnit 5 y MockMvc. Las de integración extienden la clase base existente `PruebaIntegracion` (PostgreSQL real con Testcontainers).
- Hay que respetar el estilo y la organización en paquetes del código existente, en español.
- Las pruebas existentes tienen que seguir pasando.
