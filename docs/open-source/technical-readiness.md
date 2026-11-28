# Preparación técnica y seguridad — GarantIA

**Equipo B** · Amador Sierra y Adrian Barranquero · Práctica 9 · Revisión de `main` y de todo el historial (68 commits) de `amadorsierra/garantIA-platform`.

> **Supuesto:** se publica todo el repositorio salvo lo que aquí se propone sacar. El repo **ya es público**, así que lo que hay en el historial ya está expuesto.

## 1. Estructura del repositorio

- **Se publica:** `backend/`, `frontend/`, `.github/workflows/`, `docs/hu-*` (diseño de cada historia) y `herramientas/prototipo-hu08/`.
- **Se saca:** `docs/reuniones/` (grabaciones y transcripciones de reuniones) y `docs/metricas/` (gestión interna).
- **Falta:** `.gitignore` en la raíz (no se ignoran los `.env`), `LICENSE` y un `README.md` con contenido (ahora solo tiene el título).

## 2. Secretos y datos sensibles

| Hallazgo | Gravedad | Decisión |
|---|---|---|
| 9 grabaciones `.mp4` (74 MB) y 9 transcripciones de las reuniones en `docs/reuniones/` | **Alta** (datos personales, RGPD) | Borrar del historial y forzar el push |
| Contraseña por defecto de la base de datos (`garantia`) en `application.yaml` | Media | Quitar el valor por defecto |
| Cuenta de Administrador de demostración con `Demo1234` (solo en el perfil `dev`) | Media | Mantenerla solo en `dev` y documentarlo |
| Correos personales en los autores de los commits | Baja | Se acepta; usar el correo `noreply` de GitHub a partir de ahora |
| Claves de API, tokens o claves privadas | — | No se ha encontrado ninguno |

## 3. Dependencias y licencias

- **Backend:** Spring Boot y Flyway (Apache-2.0), PostgreSQL JDBC (BSD-2), Lombok y Testcontainers (MIT).
- **Frontend:** de los 241 paquetes, los que acaban en la app son todos MIT. Las MPL-2.0 (`lightningcss`) y otras licencias son solo herramientas de compilación.
- **Conclusión:** no hay ninguna GPL ni AGPL, así que las dependencias no limitan la licencia que elija el Equipo C.
- **Decisión:** activar Dependabot.

## 4. Configuración

- **Bien:** los parámetros sensibles van en variables de entorno, el administrador inicial no tiene contraseña por defecto y los datos de demostración solo se cargan en el perfil `dev`.
- **Cambiar:** quitar los valores por defecto de `application.yaml` para que falle al arrancar si no se configura, añadir un `.env.example` y documentar que la API (HTTP Basic) solo se despliega con HTTPS.

## 5. Tests y CI/CD

- **Hay:** CI en cada PR con pruebas de backend contra PostgreSQL real, pruebas de aceptación por criterio, y `lint`, pruebas y `build` del frontend.
- **Cambiar:**
  - Quitar `continue-on-error` del job de aceptación y `--passWithNoTests` del de frontend.
  - Proteger `main`: CI en verde y 1 revisión obligatoria.
  - Activar secret scanning, push protection y CodeQL, que son gratis en repos públicos.

## 6. Tres riesgos que hay que resolver antes de publicar

| # | Riesgo | Acción |
|---|---|---|
| 1 | **Grabaciones de las reuniones en el historial:** exponen datos personales del equipo | `git filter-repo --path docs/reuniones --invert-paths`, forzar el push y guardarlas en un sitio privado. **Inmediata** |
| 2 | **Credenciales por defecto y administrador de demostración:** un despliegue mal configurado arrancaría con contraseñas públicas | Quitar los valores por defecto, `.env.example` y avisar de que `dev` no es para producción |
| 3 | **El CI no bloquea lo suficiente:** se podrían integrar PRs externos que rompen criterios o añaden dependencias vulnerables | Aceptación obligatoria, protección de `main`, Dependabot y CodeQL |

**Coordinar:** con el Equipo C, el README técnico y la licencia; con el Equipo A, confirmar que `docs/hu-*` y `herramientas/` se publican.
