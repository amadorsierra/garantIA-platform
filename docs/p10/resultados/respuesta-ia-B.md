# Respuesta final de la IA — Experimento B (texto + modelos)

Implementado y entregado sin compilar: en su entorno no había Maven. Comprobado: solo modificó `exp-b`; la carpeta `exp-a` sigue igual que cuando terminó A.

## Archivos

- **Creados:**
  - `V4__bloqueo_cuentas.sql` (columnas del bloqueo y tabla `eventos_seguridad`)
  - `PropiedadesBloqueo` y `BloqueoConfig` (parámetros validados y bean `Clock`)
  - `AutenticacionConBloqueo` y `BloqueoCuentasService`
  - `RegistroEventosSeguridad`, `EventoSeguridad`, su repositorio y `TipoEventoSeguridad`
  - `GestionBloqueosService`, `EstadoBloqueoVista` y `EventoSeguridadVista`
  - `RelojAjustable` y `RelojDePruebas` (reloj controlable en las pruebas)
  - 7 clases de prueba
- **Modificados:**
  - `Usuario` (`@DynamicUpdate`)
  - `UsuarioRepository`
  - `SecurityConfig`
  - `RespuestasSeguridad` (solo el comentario)
  - `AdminController`: `GET /api/admin/bloqueos`, `POST /api/admin/usuarios/{id}/desbloqueo` y `GET /api/admin/eventos-seguridad`
  - `application.yaml` (`umbral-intentos` = 5, `duracion-bloqueo` = 15m)
  - `docs/hu-26/T2-matriz-permisos.md`
  - `VerificacionAccesosTest`

## Pruebas

Las pruebas están organizadas por T1–T11 del DSM y cada una indica su propiedad (P1–P8). Cada una comprueba también el caso contrario: lo que no debe pasar.

## Decisiones que declaró

- **P4:** la respuesta es igual para contraseña incorrecta, correo inexistente y cuenta bloqueada.
- Con la cuenta bloqueada también se comprueba la contraseña con BCrypt, para que el tiempo de respuesta no delate el bloqueo.
- **SC4 / M3:** los intentos durante el bloqueo no lo alargan.
- **P8:** se registran los eventos en una tabla y en el log, sin la contraseña.
- Bloqueo pesimista, más `@DynamicUpdate` frente a actualizaciones simultáneas.

## Riesgo que detectó fuera del alcance

La API de registro (`/api/auth/registro`) devuelve 409 si el correo ya existe, así que se puede enumerar usuarios por esa vía (M2).

## Lo que declaró pendiente

- No ejecutó las pruebas.
- Con dos contextos de Spring con reloj ajustable, las pruebas tardan más.
- Queda una pequeña diferencia de tiempo en la base de datos entre los casos de P4.
