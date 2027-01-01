# Cómo contribuir a GarantIA

Gracias por querer ayudar. Puedes contribuir con código, documentación, avisos de errores o textos de prueba para el detector de datos personales. Al participar aceptas el [código de conducta](CODE_OF_CONDUCT.md).

## Reglas propias del proyecto

GarantIA trata con problemas de personas reales, así que estas reglas se aplican siempre. Un pull request que incumpla alguna no se fusiona.

1. **Nunca datos personales reales.** Tampoco facturas ni tickets. Vale para issues, pull requests, ejemplos, capturas y el CSV de evaluación. Invéntate los datos.
2. **Ninguna clave en el código.** Las claves van en variables de entorno; la de DeepSeek, en `DEEPSEEK_API_KEY`.
3. **Todo texto que salga hacia una IA externa pasa antes por el detector**, con `OcultadorDatosSensibles`.
4. **No se acusa a comercios ni marcas concretas** en los ejemplos ni en los datos de prueba. Escribe «la tienda» o «el fabricante».

Si has publicado un dato real por error, avisa cuanto antes a un mantenedor. Editar el texto no basta, porque GitHub guarda las versiones anteriores.

## Avisar de un error o proponer algo

Usa los [formularios de issues](https://github.com/amadorsierra/garantIA-platform/issues/new/choose):

| Quieres… | Dónde |
|---|---|
| Avisar de un error | Formulario [Avisar de un error](https://github.com/amadorsierra/garantIA-platform/issues/new?template=bug.yml) |
| Proponer una funcionalidad | Formulario [Propuesta](https://github.com/amadorsierra/garantIA-platform/issues/new?template=propuesta.yml) |
| Avisar de un texto que el detector no reconoce o marca por error | Formulario [El detector no reconoce un texto](https://github.com/amadorsierra/garantIA-platform/issues/new?template=detector.yml) |
| Preguntar algo | [Discussions](https://github.com/amadorsierra/garantIA-platform/discussions) |
| Avisar de un fallo de seguridad | **En privado**, como explica [SECURITY.md](SECURITY.md) |

Antes de abrir una issue, comprueba que no exista ya. El comité revisa cada semana las que tienen la etiqueta `triage`, con el objetivo de responder en menos de 7 días.

Si el cambio es grande, abre primero una propuesta y espera respuesta antes de programar. Así evitas trabajar en algo que quizá no encaje.

## Preparar el entorno

Necesitas Java 21, Node.js LTS y Docker. Sigue el [arranque rápido del README](README.md#arranque-rápido): explica también la variante de PowerShell y las cuentas de demostración.

## Enviar un pull request

1. **Elige una issue** y comenta que te encargas. Cada pull request resuelve una sola issue.
2. **Crea una rama desde `main`** con el formato `tipo/descripcion`, por ejemplo `feat/detectar-matriculas`. Los tipos habituales son `feat`, `fix`, `docs`, `test` y `chore`. Si no eres del equipo, haz antes un fork.
3. **Escribe primero la prueba** (TDD): una que falle, después el código que la hace pasar y, por último, la limpieza.
4. **Haz los commits firmados y con formato** (ver más abajo).
5. **Comprueba los cambios en local** con los comandos del apartado siguiente.
6. **Abre el pull request** contra `main`, rellena la plantilla y escribe `Closes #n` con el número de la issue. No uses referencias a ClickUp.

Procura que sea pequeño. Si pasa de unas 400 líneas, divídelo.

### Commits

Usamos [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/) en español. El ámbito es el componente o la historia:

```text
feat(privacidad): detectar matrículas de vehículo
fix(HU-16): corregir la paginación con filtros
```

Firma cada commit con `-s`:

```bash
git commit -s -m "feat(privacidad): detectar matrículas de vehículo"
```

Eso añade una línea `Signed-off-by` con tu nombre y tu correo. Con ella declaras que puedes aportar ese código, según el [Developer Certificate of Origin](https://developercertificate.org/) (DCO). No pedimos firmar ningún CLA. La firma queda pública; si no quieres mostrar tu correo, configura en Git la dirección `noreply` que te da GitHub.

Si se te olvidó firmar el último commit, usa `git commit --amend -s --no-edit`. Para varios, `git rebase --signoff main`.

## Comprobar los cambios en local

Ejecuta lo que corresponda a lo que hayas tocado.

Backend, desde `backend/` y con Docker en marcha (en PowerShell, `.\mvnw.cmd`):

```bash
./mvnw verify
./mvnw verify -Paceptacion
```

Frontend, desde `frontend/`:

```bash
npm ci
npm run lint
npm test
npm run build
```

Si cambias una regla del detector, `EvaluacionDeteccionTest` comprueba que la precisión no baje del 95 % ni la exhaustividad del 85 %. Forma parte de `./mvnw verify`.

Si añades una historia nueva, sube sus pruebas de aceptación con `@Disabled("Pendiente de HU-xx")` hasta que esté terminada, para no dejar `main` en rojo.

## Requisitos para fusionar

- Los tres trabajos del CI están en verde: backend, aceptación y frontend. El de aceptación todavía no bloquea la fusión de forma automática, así que lo comprueba quien revisa.
- El código nuevo tiene pruebas.
- La documentación está actualizada, si el cambio lo requiere.
- No quedan comentarios importantes sin resolver.
- Todos los commits están firmados con `-s`.
- Hay **una aprobación** de un mantenedor distinto del autor.
- Hay **dos aprobaciones**, de personas distintas del autor, si toca una zona sensible.

**Zonas sensibles:**

- Los paquetes `seguridad`, `usuario`, `admin`, `privacidad`, `ia` y `similares` de `backend/src/main/java/es/uma/garantia/`.
- Las dependencias: `backend/pom.xml`, `frontend/package.json` y `frontend/package-lock.json`.

GitHub no exige por sí solo la segunda aprobación: quien fusiona tiene que comprobar que está.

Fusiona un mantenedor, con **squash**. Si hay desacuerdo sobre un cambio, se resuelve como dice [GOVERNANCE.md](GOVERNANCE.md#desacuerdos).

## Primeras contribuciones

Busca la etiqueta [`good first issue`](https://github.com/amadorsierra/garantIA-platform/issues?q=is%3Aissue+is%3Aopen+label%3A%22good+first+issue%22). Estas tres tareas están pensadas para empezar:

| Tarea | ¿Hay que programar? | Archivos                                                                                                                                                                                                                                                                                                                                                                        |
|---|---|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Añadir 10 textos inventados al conjunto de evaluación del detector | No | [`casos-evaluacion.csv`](backend/src/test/resources/privacidad/casos-evaluacion.csv)                                                                                                                                                                                                                                                                                            |
| Detectar matrículas españolas (`0000 BBB`) | Sí, siguiendo un patrón que ya existe | [`TipoDatoSensible.java`](backend/src/main/java/es/uma/garantia/privacidad/TipoDatoSensible.java), [`DetectorPorReglas.java`](backend/src/main/java/es/uma/garantia/privacidad/DetectorPorReglas.java), [`DetectorPorReglasTest.java`](backend/src/test/java/es/uma/garantia/privacidad/DetectorPorReglasTest.java) y [la T1 de HU-08](docs/hu-08/T1-tipos-datos-personales.md) |
| Crear un `.mailmap` que unifique los nombres de autor repetidos | No | `.mailmapA`                                                                                                                                                                                                                                                                                                                                                                     |

En el CSV, cada línea es un texto y los tipos de dato que contiene, separados por `|`. El último campo queda vacío si no hay ninguno:

```text
Mi DNI es 12345678Z y la tienda no me deja devolver el móvil;DNI
```

El texto no puede llevar punto y coma, porque es el separador. Etiqueta lo que marcaría una persona, aunque el detector no lo encuentre.

## Licencia de las aportaciones

Conservas los derechos de lo que aportas y lo publicas con la misma licencia que la parte que cambias:

- **Apache 2.0** para el código (`backend/`, `frontend/` y `herramientas/`).
- **CC BY 4.0** para `docs/` y para `casos-evaluacion.csv`.

El detalle está en [LICENSE](LICENSE) y [NOTICE](NOTICE).
