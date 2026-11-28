# GarantIA como proyecto Open Source: visión común y cierre

**Todo el equipo** · Práctica P9 · 28 de noviembre de 2026

Este documento recoge lo que acordamos entre los ocho antes de repartirnos el trabajo (Actividad 1) y lo que respondemos al final (Actividad 4). Las decisiones concretas están en los documentos de cada equipo y en el plan común:

| Documento | Equipo |
|---|---|
| [open-source-strategy.md](open-source-strategy.md) | A · Estrategia y alcance |
| [technical-readiness.md](technical-readiness.md) | B · Preparación técnica y seguridad |
| [community-readiness.md](community-readiness.md) | C · Licencia, documentación y colaboración |
| [governance-and-sustainability.md](governance-and-sustainability.md) | D · Gobernanza y sostenibilidad |
| [open-source-launch-plan.md](open-source-launch-plan.md) | Todos · Plan de lanzamiento |

---

## Actividad 1. Análisis inicial del proyecto

### Qué es GarantIA

GarantIA es un foro donde una persona que ha tenido un problema con la garantía de un producto, comprado en una tienda online o física, abre un caso y pide ayuda. Quienes le ayudan son otros usuarios que han pasado por algo parecido. La IA no sustituye a esa comunidad: la idea es que actúe como gestora de las conversaciones, buscando casos similares, clasificando, resumiendo o ayudando a redactar una reclamación.

Hoy, al cerrar el Sprint 1, tenemos la base del foro: registro, roles, consulta de casos y un detector de datos personales. Las funciones de IA todavía no existen.

### ¿Por qué queremos abrir el proyecto?

- **Porque ya es público, pero no es Open Source.** El repositorio se puede ver en GitHub, pero no tiene licencia, así que nadie puede reutilizar el código legalmente. Además, contiene material que no debería estar ahí. Abrirlo bien es, sobre todo, ordenar algo que ya está a la vista.
- **Para que no muera con la asignatura.** Queremos que otros estudiantes, en próximas ediciones o en un TFG, puedan retomarlo sin depender de nosotros.
- **Para que el detector de datos personales sirva a otros.** Reconoce DNI, NIE, teléfonos, correos, IBAN, tarjetas, direcciones y nombres en textos en español, y comprueba los dígitos de control. Cualquier proyecto que reciba textos de usuarios en español puede aprovecharlo.
- **Para que alguien de fuera revise la seguridad.** El registro, el inicio de sesión y los permisos por rol son lo más delicado que hemos hecho. Cuantos más ojos lo revisen, mejor.
- **Porque encaja con la idea del producto.** GarantIA se basa en que unos usuarios ayudan a otros, y un proyecto abierto funciona de la misma forma.

### ¿Qué comunidad queremos atraer?

No buscamos una comunidad grande. Un foro de garantías en español tiene un público reducido, y aún no está terminado. Nos interesan tres perfiles:

1. **Estudiantes que continúen el desarrollo.** Es el perfil más probable y el que más nos importa: necesitan arrancar el proyecto fácilmente y encontrar un backlog público y ordenado.
2. **Desarrolladores que trabajan con textos en español** y quieren reutilizar el detector.
3. **Personas sin perfil técnico** que aporten textos de ejemplo que el detector no reconoce. Basta con añadir una línea a un CSV.

Más adelante podrían interesarse asociaciones de consumidores o la oficina de consumo de un ayuntamiento que quieran desplegar el foro. Para eso, antes tiene que tener moderación y estar listo para producción.

### ¿Qué publicamos y qué dejamos fuera?

| Se publica | Se queda fuera |
|---|---|
| `backend/` y `frontend/` (el producto) | `docs/reuniones/`: 9 grabaciones y 9 transcripciones con nuestra voz y conversaciones. Son datos personales y hay que borrarlas también del historial. |
| `herramientas/prototipo-hu08/` y el conjunto de evaluación del detector | `docs/metricas/`: métricas internas del equipo, con horas por persona. |
| `.github/workflows/` (el CI) | El espacio de ClickUp: lo que tenga que ser público pasa a GitHub Issues. |
| `docs/hu-*` (diseño de cada historia) y `docs/open-source/` (estas decisiones) | Cualquier clave de un futuro proveedor de IA: solo irá en variables de entorno. |
| Datos de demostración, indicando que son solo para desarrollo | |

### ¿En qué estado de madurez está?

Está en una **fase inicial**: versión `0.0.1-SNAPSHOT`, sin ninguna release.

- **Lo que funciona.** En el Sprint 1 entregamos 4 historias de usuario (26 puntos): HU-01 Creación de cuenta, HU-26 Permisos por rol, HU-16 Consulta de casos y HU-08 Advertencia de datos sensibles. Hay 38 pruebas de aceptación: 37 en verde y 1 desactivada a la espera de los adjuntos (HU-03). Además, el CI comprueba backend y frontend en cada PR.
- **Lo que falta para que sea un foro de verdad.** No se pueden publicar casos (HU-02) ni responderlos (HU-13), no se puede marcar un caso como resuelto (HU-07) y no hay moderación. Ahora mismo solo se consultan los casos de demostración.
- **Lo que falta para que sea GarantIA.** Ninguna de las funciones de IA está implementada.

Es una buena base técnica para otros desarrolladores, pero no está preparado para usuarios reales ni para producción.

### ¿Qué dificultades tendría una persona externa?

- **No sabría qué es ni cómo arrancarlo.** El README solo tiene el título, y para arrancar hace falta Java 21, Node, Docker y el perfil `dev`. Nada de eso está explicado.
- **No podría reutilizarlo legalmente**, porque no hay licencia.
- **No encontraría por dónde empezar.** No hay issues, ni `CONTRIBUTING`, ni plantillas. El backlog está en ClickUp, al que no tiene acceso, y los commits mencionan identificadores de ClickUp que no le dicen nada.
- **Le costaría probar el foro.** No puede crear casos, solo ver los de demostración. Además, la sesión se pierde al recargar la página, porque las credenciales solo se guardan en memoria. Yo lo implementé así en el formulario de inicio de sesión (HU-01 T5), y para alguien que no lo sepa puede parecer un fallo.
- **Las pruebas del backend necesitan Docker**, porque usan Testcontainers, y sin Docker no se pueden ejecutar.
- **Esperaría IA y no la encontraría.** El nombre lo sugiere, pero todavía no está.
- **Todo está en español.** Es lógico por el dominio (garantías en España, DNI, NIE), pero limita a quién llega. Por eso solo describiremos el detector también en inglés.
- **La clonación pesa más de lo necesario** por las grabaciones de las reuniones, unos 74 MB.

### Visión compartida

> Queremos que GarantIA sea un proyecto que otros puedan **retomar y reutilizar**, no un producto con usuarios desde el primer día. Primero regularizamos el repositorio, que ya es público: quitamos las grabaciones y las métricas, añadimos la licencia y escribimos la documentación. Después publicamos la primera versión (`v0.1.0`), cuando el foro permita publicar, responder y cerrar casos. La IA la presentaremos siempre como planificada, nunca como disponible.

---

## Actividad 4. Cierre

### ¿Está el proyecto preparado para publicarse hoy?

**No.** El código está en buen estado para su fase: tiene pruebas de aceptación por criterio, CI en cada PR, la configuración sensible en variables de entorno, y el Equipo B no ha encontrado claves ni tokens. Pero el repositorio no está listo para que lo use o lo mejore alguien de fuera:

- **Contiene datos personales:** las 9 grabaciones y transcripciones de nuestras reuniones están en el historial.
- **No tiene licencia**, así que nadie puede reutilizar el código legalmente.
- **No se puede arrancar sin ayuda:** el README solo tiene el título y no hay guía para contribuir.
- **`main` no está protegida** y las pruebas de aceptación no bloquean la integración.
- **Como foro, todavía no funciona:** no se pueden publicar ni responder casos.

Lo bueno es que casi todo esto es trabajo de preparación, no de desarrollo. La regularización (tareas 1 a 8 del plan) la podemos hacer en pocos días. Lo que de verdad nos separa de la primera publicación (`v0.1.0`) son HU-02, HU-13 y HU-07, que van en el Sprint 2.

### ¿Cuál es el principal riesgo de abrirlo en su estado actual?

**Las grabaciones de las reuniones.** El repositorio ya es público, así que este riesgo no es futuro: está ocurriendo ahora. Cualquiera puede descargar nuestras voces y conversaciones, que son datos personales, y no sabemos si alguien ya lo ha hecho. Cuanto más tardemos en borrarlas, más copias puede haber.

Si además anunciáramos el proyecto así, sumaríamos un segundo riesgo: quien llegue por el nombre «GarantIA» esperará IA, encontrará un foro en el que no se pueden publicar casos y no volverá.

### ¿Cuál sería la primera tarea que realizaríamos mañana?

**Borrar las grabaciones y las métricas del historial.** Son las tareas 1 y 2 del plan:

1. Guardar una copia de `docs/reuniones/` y `docs/metricas/` en la entrega privada de la asignatura.
2. Avisar a los 8 de que no abran nuevas ramas hasta terminar.
3. Ejecutar `git filter-repo --path docs/reuniones --path docs/metricas --invert-paths` y forzar el push.
4. Que todos volvamos a clonar el repositorio, y comprobar que el historial ya no contiene esas carpetas.

Va antes que la licencia porque no queremos licenciar ese material, y antes que cualquier otra cosa porque es lo único que hoy está causando un daño real.

### ¿Qué podría hacer fracasar el proyecto aunque el código sea público?

- **Que nadie lo mantenga cuando acabe la asignatura.** Es el riesgo más probable. Si los 8 lo dejamos a la vez, el código seguirá ahí, pero nadie responderá issues ni revisará PRs. Por eso al terminar el curso tenemos que confirmar quién sigue y, si no sigue nadie, decirlo en el README.
- **Que nadie consiga arrancarlo.** Si alguien que llega necesita más de 15 minutos o se atasca con Docker o con el perfil `dev`, se irá sin contribuir.
- **Que el foro no tenga a quién ayudar.** GarantIA depende de que haya usuarios que ya pasaron por un problema parecido. Un foro de ayuda vacío no ayuda a nadie, aunque el código sea perfecto. Sin una organización que lo despliegue y lo dé a conocer, por ejemplo una asociación de consumidores, el producto no cumple su objetivo, aunque el detector sí pueda reutilizarse.
- **Que prometamos más de lo que hay.** Si la IA aparece como disponible y no lo está, perdemos la confianza de quien llegue. La IA tiene que aparecer siempre como planificada hasta que exista.
- **Que un despliegue sin moderación salga mal.** Si alguien lo pone en marcha antes de tener moderación y se llena de spam o de datos personales, el proyecto se asociaría a ese fallo. Por eso el README dirá que no es apto para producción.
