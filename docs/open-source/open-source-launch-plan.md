# Plan de lanzamiento de GarantIA como Open Source

**Todo el equipo** · Práctica P9 · Actividad 3 · 28 de noviembre de 2026

Este plan une las decisiones de los cuatro equipos (A: estrategia, B: preparación técnica, C: licencia y colaboración, D: gobernanza). Al ponerlas juntas encontramos algunas contradicciones y huecos. En el apartado 1 explicamos cómo las hemos resuelto, y el resto del plan ya aplica esas correcciones. Si un documento de equipo dice otra cosa, manda este plan.

**Punto de partida.** El repositorio ya es público, pero no tiene licencia, contiene grabaciones de nuestras reuniones y el foro aún no permite publicar casos. Por eso separamos dos momentos: la **regularización**, que hacemos ya, y la **primera publicación** (`v0.1.0`), que hacemos cuando el foro funcione de principio a fin.

---

## 1. Incoherencias detectadas y cómo las resolvemos

| # | Incoherencia | Entre | Decisión |
|---|---|---|---|
| 1 | B propone borrar del historial solo `docs/reuniones/`. A y C piden borrar también `docs/metricas/`. | A, B, C | Se borran **las dos carpetas** del historial: `git filter-repo --path docs/reuniones --path docs/metricas --invert-paths`. Las métricas recogen horas por persona y no aportan nada a un externo. Antes se guarda una copia en la entrega privada de la asignatura. |
| 2 | B propone quitar las contraseñas por defecto de `application.yaml`. Sin embargo, A y C exigen que un externo arranque el proyecto en menos de 15 minutos con `docker compose up -d` y el perfil `dev`, y eso necesita esos valores. | B, A, C | Los valores de la base de datos local (`garantia`/`garantia`, los mismos que `compose.yaml`) **se mueven a `application-dev.yaml`**. `application.yaml` se queda sin valores por defecto, así que fuera de `dev` la aplicación no arranca si no se configuran las variables. Se añade un `.env.example`. Así se cumplen las dos cosas. |
| 3 | C pide una aprobación para fusionar. D pide **dos** en autenticación, roles, datos personales y dependencias. | C, D | Una aprobación en general y **dos en las zonas sensibles**: los paquetes `seguridad`, `usuario`, `admin` y `privacidad`, `pom.xml` y `package.json`. GitHub exige una aprobación en `main`, y un `CODEOWNERS` asigna esas zonas al comité. La regla de las dos aprobaciones se escribe en `CONTRIBUTING.md`. |
| 4 | C deja en manos de D a los mantenedores, el contacto del código de conducta, el responsable del triage y la conformidad de los autores. D no fija ninguno. | C, D | Se fijan en el apartado 2 de este plan. |
| 5 | Número de pruebas de aceptación: C dice 30, las métricas del Sprint 1 dicen 36 y el código tiene **38**, de las que 37 están activas y 1 desactivada (HU-08 CA2, pendiente de HU-03). | C, M6 | Usamos lo que dice el código: **38 pruebas, 37 activas**. Se corrige en el README y en la nota del CI. |
| 6 | Grabaciones de las reuniones: A dice 8 y B dice 9. | A, B | Son **9 grabaciones y 9 transcripciones** (74 MB). |
| 7 | C propone como *good first issue* detectar matrículas, pero el diseño de HU-08 (`docs/hu-08/T1-tipos-datos-personales.md`) las excluyó en el Sprint 1. | C, diseño HU-08 | Se mantiene la issue: la exclusión era solo para el Sprint 1. En el mismo PR se actualiza la T1 de HU-08 para pasar las matrículas de «no se detectan» a «pendiente». |
| 8 | A propone HU-04 y HU-15 como *good first issues*. C las rechaza por ser demasiado grandes. | A, C | Mandan las de C, porque A le delegó esa elección. HU-04 y HU-15 se etiquetan como `help wanted`. |
| 9 | C atribuye a B la caché de Maven del CI, pero B no la incluye. Además, `cache: maven` ya está activo: lo que falló en el último run de `main` fue la descarga de Maven del wrapper. | B, C | Lo hace **B**: cachear `~/.m2/wrapper` en el CI y relanzar el run. |
| 10 | Nadie clasificó `docs/open-source/`. | A | **Se publica**, porque explica cómo se gobierna el proyecto. El contenido de D pasa además a un `GOVERNANCE.md` en la raíz. |
| 11 | A habla de 14 identidades de autor y C de 15. | A, C | Son **15 nombres para 8 personas**. Se unifican con un `.mailmap`, que es una de las *good first issues*. |

---

## 2. Gobernanza inicial (cierra la incoherencia 4)

Aplicamos el modelo de D, un **Steering Committee** de 3 personas, con estos nombres propuestos según lo que cada uno hizo en el Sprint 1. Los confirmamos en la reunión y se revisan cada 3 meses.

| Papel | Quién | Por qué |
|---|---|---|
| Comité: backend y seguridad | Amador | Dueño del repositorio. Hizo el control de acceso, las contraseñas y la detección de HU-08. |
| Comité: frontend | Tomás | Hizo el diseño y la visualización de casos, y revisó gran parte del frontend. |
| Comité: pruebas | Jose | Escribió todas las pruebas de aceptación (T0). |
| Administradores del repositorio, con 2FA | Amador y Tomás | D pide al menos dos, para no depender de una sola cuenta. |
| Contacto del código de conducta | Carlos y Fabián | Fuera del comité, para que una queja contra un miembro del comité pueda llegar a otra persona. Usan un correo del proyecto, no uno personal. |
| Triage semanal de issues | Rotatorio entre los 3 del comité | Evita que una sola persona cargue con él y sirve como medida para el primer indicador de salud. |
| Conformidad de los 8 autores con la licencia | El comité | Cada autor la confirma con un comentario en el PR que añade `LICENSE`. |

---

## 3. Roadmap de apertura

### Antes de publicar (regularización, ya)

El orden importa: primero limpiamos el historial y después licenciamos, para no licenciar las grabaciones.

| # | Tarea | Responsable | Depende de |
|---|---|---|---|
| 1 | Guardar las grabaciones, las transcripciones y las métricas en la entrega privada de la asignatura | Scrum Master | — |
| 2 | **Resolver datos sensibles:** borrar `docs/reuniones/` y `docs/metricas/` de todo el historial, forzar el push y que los 8 volvamos a clonar | B | 1 |
| 3 | **Resolver secretos y configuración:** mover los valores de la base de datos a `application-dev.yaml`, añadir `.env.example` y avisar de que `dev` y `Demo1234` no son para producción | B | — |
| 4 | **Revisar dependencias:** activar Dependabot, secret scanning, push protection y CodeQL | B | — |
| 5 | **Endurecer el CI:** quitar `continue-on-error` de aceptación y `--passWithNoTests` del frontend, y cachear el wrapper de Maven | B | — |
| 6 | **Gobernanza inicial:** confirmar el comité y los administradores (apartado 2), proteger `main` (PR, 1 aprobación, checks *Backend*, *Frontend* y *Aceptación*) y añadir `CODEOWNERS` | Comité, con B | 5 |
| 7 | **Elegir licencia:** recoger la conformidad de los 8 autores y añadir `LICENSE` (Apache 2.0, para el código), `NOTICE` y CC BY 4.0 para `docs/` y el CSV del detector | Comité, con C | 2 |
| 8 | **Preparar documentación:** `README.md` con el aviso «Versión inicial, no apta para producción», `CONTRIBUTING.md` (incluidas las dos aprobaciones en zonas sensibles), `CODE_OF_CONDUCT.md`, `SECURITY.md`, `GOVERNANCE.md` y plantillas de issue y PR | C y D | 7 |
| 9 | Migrar a GitHub Issues las 25 historias pendientes, con las etiquetas `foro`, `seguridad`, `ia`, `operacion`, `detector` y `triage` | A | — |
| 10 | Probar el README con una persona ajena al equipo: debe arrancar el proyecto en menos de 15 minutos | A | 8 |

### Primera publicación (`v0.1.0`, Sprint 2)

Solo cuando estén integradas **HU-02, HU-13 y HU-07**, es decir, cuando se puedan publicar casos, responderlos y marcarlos como resueltos.

| Tarea | Responsable |
|---|---|
| **Crear la release** `v0.1.0` en GitHub, con notas que separen lo que funciona de lo que está planificado (la IA) | Comité |
| **Publicar la documentación:** README con el roadmap, la tabla de lo que está hecho y lo que está planificado, y el párrafo en inglés sobre el detector | C |
| **Definir los canales:** Issues para bugs y propuestas, Discussions para preguntas, *Private vulnerability reporting* para fallos de seguridad y el correo del proyecto para el código de conducta | C |
| **Preparar las issues iniciales:** las 3 *good first issues* de C (10 textos nuevos para el CSV, detectar matrículas y `.mailmap`), cada una con un mentor | C, con el comité |
| **Anunciar el proyecto** en el departamento y entre los estudiantes de la próxima edición. El anuncio se centra en el detector, que es lo más reutilizable, y no promete IA | A |

### Después de publicar

| Tarea | Cómo | Responsable |
|---|---|---|
| Responder issues | Triage semanal, con la etiqueta `triage` hasta clasificarlas | Rotatorio del comité |
| Revisar contribuciones e integrar PRs | 1 aprobación, o 2 en zonas sensibles, con el CI en verde y fusión con *squash* | Mantenedores |
| Gestionar releases | Una versión `0.x` al cerrar cada sprint, con notas de cambios | Comité |
| Mantener las dependencias | Revisar las PR de Dependabot cada semana | B, después los mantenedores |
| Monitorizar la salud | Revisar los indicadores del apartado 4 una vez al mes | Comité |
| Asegurar la continuidad | Al terminar la asignatura, confirmar quién sigue. Si nadie sigue, avisarlo en el README y archivar el repositorio, como propone D | Todo el equipo |

---

## 4. Indicadores de salud

| Indicador | Cómo lo medimos | Qué permite detectar | Actuación si empeora |
|---|---|---|---|
| **Tiempo hasta la primera respuesta en issues** | Días entre que se abre una issue y el primer comentario de un mantenedor. Objetivo: menos de 7 días, ya que el triage es semanal. | Que la comunidad está desatendida y el triage no se cumple | Revisar quién tiene el turno de triage, repartirlo mejor y usar respuestas guardadas para los casos típicos, como el formulario del detector |
| **Concentración de contribuciones** | Porcentaje de PRs fusionadas en los últimos 3 meses que vienen de una sola persona (unificando autores con `.mailmap`). Alerta si supera el 50 %. | Que el proyecto depende de pocas personas, el riesgo principal de D | Revisiones cruzadas obligatorias, documentar la parte que solo conoce esa persona y abrir *good first issues* en esa zona |
| **Nuevos colaboradores** | Personas que fusionan su primera PR cada trimestre, incluidas las aportaciones al CSV del detector. Alerta si es 0. | Que cuesta atraer comunidad: el README no se entiende o las tareas iniciales no sirven | Volver a probar el README con alguien de fuera, abrir más *good first issues* y repetir el anuncio en la universidad |
| **Actividad de mantenimiento** | Días desde la última fusión en `main`, si el CI de `main` está en verde y si hay PRs de Dependabot abiertas más de 30 días | Riesgo de abandono, sobre todo al terminar la asignatura | Revisar la carga y las prioridades, reducir el alcance y, si no hay relevo, avisar en el README y archivar el repositorio |

---

## 5. Riesgos del plan

| Riesgo | Mitigación |
|---|---|
| Al reescribir el historial, alguien que no vuelva a clonar sube de nuevo las grabaciones | Avisar a los 8 antes del push forzado, comprobar después que el historial no las contiene y añadir `docs/reuniones/` al `.gitignore` |
| Las grabaciones ya se descargaron mientras el repositorio era público | No se puede deshacer. Se borran cuanto antes (tarea 2) y se asume el riesgo |
| Uno de los 8 autores no está de acuerdo con la licencia | Sin la conformidad de los 8 no se añade `LICENSE`. Si alguien se opone, se habla en el comité antes de seguir |
| La `v0.1.0` se retrasa porque el Sprint 2 prioriza la IA | El Product Owner prioriza HU-02, HU-13 y HU-07 en el Sprint 2, como propone A |
