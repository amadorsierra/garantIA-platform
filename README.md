# GarantIA

GarantIA es un foro para personas que tienen un problema con la garantía de un producto: publican su caso y otros usuarios, que quizá ya han pasado por lo mismo, les ayudan a resolverlo. Nació como proyecto de la asignatura Gestión de Proyectos Software de la Universidad de Málaga.

> [!WARNING]
> **Versión inicial, no apta para producción.** Todavía **no se pueden publicar casos** ni responderlos: solo se consultan los casos de demostración. Tampoco hay moderación.

## Estado del proyecto y roadmap

| Estado | Historia | Qué es |
|---|---|---|
| ✅ Hecho | HU-01 | Crear una cuenta |
| ✅ Hecho | HU-26 | Permisos según el rol, con registro de los cambios de rol |
| ✅ Hecho | HU-16 | Consultar los casos: listado, detalle, filtros y paginación |
| ✅ Hecho | HU-08 | Avisar de los datos personales de un texto. **Solo texto**: los adjuntos dependen de HU-03 |
| 🧪 Experimental | HU-05 / HU-18 | Buscar casos parecidos con IA ([P11](docs/p11/integracion-ia-casos-similares.md)) |
| ⏭️ Siguiente (`v0.1.0`) | HU-02 | Publicar casos |
| ⏭️ Siguiente (`v0.1.0`) | HU-13 | Responder a los casos |
| ⏭️ Siguiente (`v0.1.0`) | HU-07 | Confirmar que un caso está resuelto |
| 🗓️ Planificado con IA | HU-10 / HU-11 | Generar y editar borradores de reclamación. **No serán asesoramiento jurídico** |
| 🗓️ Planificado con IA | HU-17 | Clasificar los casos |
| 🗓️ Planificado con IA | HU-19 | Resumir los casos resueltos |
| 🗓️ Planificado con IA | HU-20 | Detectar contenido inapropiado |

## Requisitos

- **Java 21**
- **Node.js LTS**, la versión que usa el CI
- **Docker**, para la base de datos y también para las pruebas del backend, que usan Testcontainers

No hace falta instalar Maven: el repositorio incluye el wrapper (`mvnw`).

## Arranque rápido

Con Docker en marcha, clona el repositorio:

```bash
git clone https://github.com/amadorsierra/garantIA-platform.git
cd garantIA-platform
```

**Terminal 1: base de datos y backend**, desde la raíz del repositorio.

En Linux o macOS:

```bash
cd backend
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

En Windows, con PowerShell (las comillas son necesarias):

```powershell
cd backend
docker compose up -d
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

**Terminal 2: frontend**, desde la raíz del repositorio:

```bash
cd frontend
npm ci
npm run dev
```

Abre <http://localhost:5173>. El backend escucha en el puerto 8080 y la base de datos en el 5432, así que los dos tienen que estar libres.

## Cuentas de demostración

Todas tienen la contraseña `Demo1234`.

| Correo | Rol | Qué puede probar |
|---|---|---|
| `marta@garantia.local` | Usuario Afectado | Ver casos, comprobar un texto y buscar casos parecidos |
| `pablo@garantia.local` | Usuario Ayudante | Ver casos |
| `moderador@garantia.local` | Moderador | Ver casos (la moderación aún no existe) |
| `admin@garantia.local` | Administrador | Ver casos y, por la API, cambiar roles y consultar su registro |

**Solo existen con el perfil `dev`**, que carga los datos de `backend/src/main/resources/db/demo/`. No uses ese perfil en un servidor accesible desde fuera: la contraseña es pública.

## Variables de entorno

Para desarrollar en local no hace falta definir ninguna. Salen de [`application.yaml`](backend/src/main/resources/application.yaml):

| Variable | Para qué sirve | Valor por defecto |
|---|---|---|
| `DB_URL` | Dirección JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/garantia` |
| `DB_USUARIO` | Usuario de la base de datos | `garantia` |
| `DB_PASSWORD` | Contraseña de la base de datos | `garantia` (solo para local) |
| `GARANTIA_ADMIN_EMAIL` | Correo de la primera cuenta de Administrador | Vacío: no se crea |
| `GARANTIA_ADMIN_PASSWORD` | Contraseña de esa cuenta | Vacío: no se crea |
| `DEEPSEEK_API_KEY` | Clave de DeepSeek para buscar casos parecidos | Vacío: la búsqueda funciona sin IA, por palabras en común |
| `GARANTIA_IA_PROMPT` | Versión del prompt: `v1` o `v2` | `v2` |

Defínelas en la terminal antes de arrancar el backend, porque la aplicación no lee archivos `.env`. Nunca las escribas en el código.

Si configuras `DEEPSEEK_API_KEY`, la descripción del problema y las de los casos se envían a DeepSeek, que procesa los datos en China. Antes se ocultan los datos personales detectados, pero [el detector no los encuentra todos](#detector-de-datos-personales).

## Pruebas

Backend, desde `backend/` y con Docker en marcha:

```bash
./mvnw verify                # pruebas unitarias y de integración
./mvnw verify -Paceptacion   # solo las pruebas de aceptación
```

En PowerShell, usa `.\mvnw.cmd` en lugar de `./mvnw`.

Hay 38 pruebas de aceptación, 37 activas. La otra está desactivada hasta que se puedan adjuntar documentos (HU-03). Ninguno de los dos comandos llama a DeepSeek ni necesita clave.

Frontend, desde `frontend/`:

```bash
npm test
npm run lint
npm run build
```

## Arquitectura

El frontend (React 19 y Vite) llama a la API REST del backend (Spring Boot 4 y Java 21), que guarda los datos en PostgreSQL 16. Flyway crea el esquema. La autenticación es HTTP Basic, sin sesión en el servidor.

**Paquetes del backend**, en `backend/src/main/java/es/uma/garantia/`:

| Paquete | Qué hace |
|---|---|
| `seguridad` | Roles, permisos y control de acceso a la API |
| `usuario` | Registro de cuentas y contraseñas |
| `admin` | Cambio de roles y creación del primer administrador |
| `caso` | Consulta de casos y respuestas |
| `privacidad` | Detector de datos personales y ocultación antes de usar la IA |
| `ia` | Cliente de DeepSeek, detrás de la interfaz `ProveedorIa` |
| `similares` | Búsqueda de casos parecidos y alternativa sin IA |
| `comun` | Paginación y respuestas de error |

**Rutas del frontend**, en [`App.jsx`](frontend/src/App.jsx):

| Ruta | Pantalla | Acceso |
|---|---|---|
| `/registro` | Crear cuenta | Público |
| `/entrar` | Iniciar sesión | Público |
| `/casos` | Listado de casos | Con sesión |
| `/casos/:id` | Detalle de un caso | Con sesión |
| `/comprobar-texto` | Detector de datos personales | Usuario Afectado |
| `/casos-parecidos` | Búsqueda de casos parecidos | Usuario Afectado |

**Diseño y decisiones:**

- HU-01, registro: [datos](docs/hu-01/T1-datos-registro.md) y [formulario](docs/hu-01/T2-diseno-formulario-registro.md)
- HU-08, datos personales: [tipos](docs/hu-08/T1-tipos-datos-personales.md), [métodos](docs/hu-08/T2-metodos-deteccion.md), [flujo del aviso](docs/hu-08/T3-flujo-advertencia.md) y [evaluación](docs/hu-08/T5-evaluacion-deteccion.md)
- HU-16, consulta de casos: [presentación](docs/hu-16/T1-presentacion-casos.md) y [listado](docs/hu-16/T2-diseno-listado-casos.md)
- HU-26, permisos: [permisos por rol](docs/hu-26/T1-permisos-por-rol.md), [matriz](docs/hu-26/T2-matriz-permisos.md) y [verificación](docs/hu-26/T6-verificacion-accesos.md)
- P11, casos parecidos: [integración de la IA](docs/p11/integracion-ia-casos-similares.md)

## Detector de datos personales

Es la parte más fácil de reutilizar en otros proyectos. Busca datos personales en textos en español con reglas, sin IA ni servicios externos. Está en [`privacidad/`](backend/src/main/java/es/uma/garantia/privacidad) y se prueba en `/comprobar-texto` con la cuenta de Marta.

| Tipo | Cómo se comprueba |
|---|---|
| DNI y NIE | Letra de control |
| IBAN | Dígitos de control (módulo 97) |
| Tarjeta | Algoritmo de Luhn |
| Teléfono | 9 cifras que empiezan por 6, 7, 8 o 9, con o sin +34 |
| Correo electrónico | Formato |
| Dirección postal | Tipo de vía, nombre y número |
| Nombre y apellidos | Nombre de pila frecuente seguido de algún apellido |

Los dígitos de control evitan confundir un número de pedido o de serie con un dato personal.

En la [evaluación](docs/hu-08/T5-evaluacion-deteccion.md) obtuvo un **100 % de precisión** (ningún falso aviso) y un **89 % de exhaustividad** (detectó 40 de 45 datos). El conjunto tiene solo 66 textos escritos por el propio equipo, así que con textos reales el resultado será algo peor. No detecta, por ejemplo, nombres en minúsculas ni teléfonos escritos con letras.

Para repetir la medida, sin Docker, desde `backend/`:

```bash
./mvnw test -Dtest=EvaluacionDeteccionTest
```

En PowerShell: `.\mvnw.cmd test "-Dtest=EvaluacionDeteccionTest"`. La prueba falla si la precisión baja del 95 % o la exhaustividad del 85 %.

**In English.** GarantIA includes a rule-based detector of personal data (PII) in Spanish text, written in plain Java with no AI or external services. It finds Spanish ID numbers (DNI and NIE), IBANs, payment cards, phone numbers, email addresses, postal addresses and full names. Check digits are validated for DNI, NIE, IBAN and cards, so order or serial numbers are rarely mistaken for personal data. On our labelled set of 66 made-up texts it reaches 100% precision and 89% recall; expect somewhat lower figures on real text. The code is licensed under Apache 2.0 and the evaluation set under CC BY 4.0.

## Prácticas de la asignatura

Dónde está cada práctica de Gestión de Proyectos Software en este repositorio:

| Práctica | Qué es | Dónde está |
|---|---|---|
| P1 y P2 | Concepto de Operaciones (ConOps): propósito, partes interesadas, diagrama Tropos y alcance del sistema | [Documento ConOps](<docs/practicas/Documento ConOps - Proyecto GarantIA.pdf>) |
| P3 | Product Backlog: historias de usuario, tareas y priorización | [Memoria P3-P6](docs/practicas/Memoria_P3-P4-P5-P6.pdf), apartado «Práctica 3» |
| P4 | Estimación, responsables y capacidad del Sprint 1 | [Memoria P3-P6](docs/practicas/Memoria_P3-P4-P5-P6.pdf), apartado «Práctica 4» |
| P5 | Control de la planificación: métricas y KPIs | [Memoria P3-P6](docs/practicas/Memoria_P3-P4-P5-P6.pdf), apartado «Práctica 5», y resultados del Sprint 1 en [docs/metricas](docs/metricas/metricas-sprint1.md) |
| P6 | Transformación en proyecto ágil (Scrum y XP) | [Memoria P3-P6](docs/practicas/Memoria_P3-P4-P5-P6.pdf), apartado «Práctica 6» |
| P7 y P8 | Desarrollo del Sprint 1 (HU-01, HU-16, HU-26 y HU-08) | Código en [backend](backend) y [frontend](frontend); diseño en [docs/hu-01](docs/hu-01), [docs/hu-08](docs/hu-08), [docs/hu-16](docs/hu-16) y [docs/hu-26](docs/hu-26); prototipo del detector en [herramientas/prototipo-hu08](herramientas/prototipo-hu08); Scrum Meetings en [docs/reuniones](docs/reuniones) |
| P9 | Apertura como proyecto open source | [docs/open-source](docs/open-source/open-source-overview.md) y los archivos [LICENSE](LICENSE), [CONTRIBUTING.md](CONTRIBUTING.md), [GOVERNANCE.md](GOVERNANCE.md), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) y [SECURITY.md](SECURITY.md) |
| P10 | Desarrollo asistido por IA con Secure Tropos y DSM | Informe, modelos y prompts en [docs/p10](docs/p10/informe-P10.md); código y pruebas de cada experimento en las ramas [`p10/exp-a-solo-texto`](https://github.com/amadorsierra/garantIA-platform/tree/p10/exp-a-solo-texto) y [`p10/exp-b-con-modelos`](https://github.com/amadorsierra/garantIA-platform/tree/p10/exp-b-con-modelos). El zip de la entrega también está en el campus virtual |
| P11 | Integración de IA: búsqueda de casos parecidos | [docs/p11](docs/p11/integracion-ia-casos-similares.md) |

## Cómo contribuir

- Lee [CONTRIBUTING.md](CONTRIBUTING.md) antes de abrir un pull request.
- Para empezar, busca las issues [`good first issue`](https://github.com/amadorsierra/garantIA-platform/issues?q=is%3Aissue+is%3Aopen+label%3A%22good+first+issue%22). Una de las vías más sencillas, sin programar, es avisar de un texto que el detector no reconoce.
- En este proyecto se aplica el [código de conducta](CODE_OF_CONDUCT.md).
- [GOVERNANCE.md](GOVERNANCE.md) explica quién decide y cómo.
- Si encuentras un fallo de seguridad, no abras una issue: sigue [SECURITY.md](SECURITY.md).

**Nunca incluyas datos personales reales** en issues, pull requests ni ejemplos.

## Licencia

- **Código** (`backend/`, `frontend/` y `herramientas/`): [Apache License 2.0](LICENSE).
- **Documentación** (`docs/`, salvo `docs/reuniones/` y `docs/metricas/`) y [conjunto de evaluación del detector](backend/src/test/resources/privacidad/casos-evaluacion.csv): [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/deed.es).

El detalle está en [NOTICE](NOTICE).
