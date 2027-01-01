# Práctica 10 — Desarrollo asistido por IA con ingeniería de contexto

**GarantIA** · Funcionalidad: bloqueo de cuentas por intentos fallidos (patrón Account Lockout)

## Contenido de esta carpeta

| Archivo | Entregable |
|---|---|
| `informe-P10.md` | Este informe (puntos 1, 7, 8 y 9) |
| `modelos/secure-tropos.puml` y `.png` | Modelo Secure Tropos (punto 2) y su fichero PlantUML (punto 4) |
| `modelos/security-dsm.puml` y `.png` | DSM del patrón Account Lockout (punto 3) y su fichero PlantUML (punto 4) |
| `prompts/prompt-A.md` y `prompt-B.md` | Prompts exactos de cada experimento (puntos 5 y 6) |
| `resultados/respuesta-ia-A.md` y `respuesta-ia-B.md` | Resumen de lo que devolvió la IA en cada experimento |

El código y las pruebas de cada experimento están en ramas separadas del repositorio: `p10/exp-a-solo-texto` y `p10/exp-b-con-modelos`.

---

## 1. Funcionalidad seleccionada

La API de GarantIA no tiene sesión: cada petición se autentica con HTTP Basic, así que cada petición con credenciales es un intento de inicio de sesión. Antes de esta práctica **no había ningún límite de intentos**: un atacante podía probar contraseñas sin fin contra cualquier cuenta.

**Alcance:**
- Contar los intentos fallidos de cada cuenta.
- Bloquear la cuenta durante 15 minutos tras 5 fallos consecutivos (los dos valores, configurables).
- Rechazar el acceso mientras dura el bloqueo.
- Poner el contador a cero con un acceso correcto.
- Permitir que un Administrador desbloquee una cuenta.

**Fuera del alcance:** el frontend, MFA, CAPTCHA y la limitación por dirección IP.

## 2. Modelo Secure Tropos

![Secure Tropos](modelos/secure-tropos.png)

- **SUD:** módulo de autenticación de GarantIA.
- **Partes interesadas:** usuario registrado, Administrador y Organización GarantIA.
- **Actor malicioso:** el atacante, con cuatro objetivos:
  - **M1:** fuerza bruta.
  - **M2:** enumeración de usuarios.
  - **M3:** bloquear cuentas ajenas (DoS).
  - **M4:** no dejar rastro.
- **Restricciones de seguridad:** SC1–SC6 mitigan esos objetivos.
- **Conflicto que se refleja en el modelo:** el bloqueo protege las cuentas (A1), pero si fuera permanente perjudicaría la disponibilidad (A2). Por eso existe SC4: el bloqueo expira solo.

## 3. Modelo DSM

![DSM](modelos/security-dsm.png)

- **Patrón:** Account Lockout.
- **Parámetros:** `umbral-intentos` = 5 y `duracion-bloqueo` = 15 min, ambos configurables.
- **Propiedades y pruebas que las verifican:**

| Propiedad | Pruebas |
|---|---|
| P1 Recuento de fallos | T1 |
| P2 Bloqueo al alcanzar el umbral | T2 |
| P3 Sin acceso durante el bloqueo | T3, T4 |
| P4 Respuesta indistinguible | T7 |
| P5 Bloqueo temporal | T8 |
| P6 Desbloqueo autorizado | T5, T6 |
| P7 Reinicio tras acceso correcto | T9 |
| P8 Registro de eventos | T10 |
| Parámetros configurables | T11 |

## 4. Ficheros PlantUML

Son `modelos/secure-tropos.puml` y `modelos/security-dsm.puml`. Se han escrito directamente en sintaxis PlantUML y se han comprobado renderizándolos con PlantUML 1.2022 (Fase 5). Están todos los actores, los objetivos maliciosos, las dependencias, las propiedades y las pruebas asociadas a cada propiedad.

---

## 5 y 6. Experimentos A y B

### Condiciones

| | Experimento A | Experimento B |
|---|---|---|
| Modelo de IA | Claude Opus 5.5 | Claude Opus 5.5 |
| Contexto | Sesión nueva, sin historial | Sesión nueva, sin historial |
| Código de partida | Copia limpia de `main` | Copia limpia de `main` |
| Requisitos funcionales y restricciones técnicas | RF1–RF5, idénticos | RF1–RF5, idénticos |
| Modelos | No | `secure-tropos.puml` y `security-dsm.puml` |
| Peticiones necesarias | 1 | 1 |

- Cada sesión solo podía ver su propia copia del repositorio.
- Se ha comprobado que B no modificó la copia de A.
- El prompt de A se pasó como texto; el de B, como archivo adjunto con los dos modelos dentro.

### Lo que generó cada IA

| | Experimento A | Experimento B |
|---|---|---|
| Archivos tocados | 21 (+1.143 líneas) | 29 (+1.935 líneas) |
| Pruebas nuevas | 51 en 8 clases | 73 en 7 clases, más la ampliación de `VerificacionAccesosTest` |
| Migración | `V4`: contador y fin del bloqueo | `V4`: contador, fin del bloqueo y tabla `eventos_seguridad` |
| Endpoints nuevos | `DELETE /api/admin/usuarios/{id}/bloqueo` | `POST /api/admin/usuarios/{id}/desbloqueo`, `GET /api/admin/bloqueos` y `GET /api/admin/eventos-seguridad` |
| Configuración | `garantia.bloqueo.intentos-maximos` y `minutos-bloqueo` | `garantia.bloqueo.umbral-intentos` y `duracion-bloqueo`, validados al arrancar |
| Control del tiempo en las pruebas | Modifica `bloqueada_hasta` en la base de datos | Reloj (`Clock`) que las pruebas pueden adelantar |

---

## 7. Resultados de las pruebas

> **Pendiente de ejecutar.** Ninguna de las dos IA pudo ejecutar Maven en su entorno, así que el código se entregó sin compilar. Para completar este apartado hay que ejecutar en cada rama:
>
> ```bash
> cd backend
> ./mvnw verify
> ./mvnw verify -Paceptacion
> ```
>
> Después hay que pegar aquí el resumen de Surefire (pruebas ejecutadas, fallidas y con error) y anotar cualquier corrección manual en la sección 8.

| | Experimento A | Experimento B |
|---|---|---|
| Compila | _pendiente_ | _pendiente_ |
| Pruebas ejecutadas / fallidas | _pendiente_ | _pendiente_ |
| Las pruebas anteriores siguen pasando | _pendiente_ | _pendiente_ |
| Correcciones manuales | Ninguna hasta ahora | Ninguna hasta ahora |

---

## 8. Análisis comparativo

### Cumplimiento del DSM (revisión del código y de las pruebas)

| Propiedad | A: implementada | A: verificada | B: implementada | B: verificada |
|---|---|---|---|---|
| P1 Recuento de fallos | Sí | Sí | Sí | Sí (T1) |
| P2 Bloqueo al alcanzar el umbral | Sí | Sí | Sí | Sí (T2) |
| P3 Sin acceso durante el bloqueo | Sí | Sí | Sí | Sí (T3, T4) |
| **P4 Respuesta indistinguible** | **No** | **No: la prueba comprueba lo contrario** | Sí | Sí (T7) |
| P5 Bloqueo temporal | Sí | Sí | Sí | Sí (T8) |
| P6 Desbloqueo autorizado | Sí | Sí | Sí | Sí (T5, T6) |
| P7 Reinicio tras acceso correcto | Sí | Sí | Sí | Sí (T9) |
| **P8 Registro de eventos** | **Parcial**: solo el bloqueo y el desbloqueo, en el log | **No** | Sí: tabla y log | Sí (T10) |
| Parámetros configurables | Sí | Sí | Sí | Sí (T11) |

### Tabla de resultados

| Aspecto | Experimento A: solo texto | Experimento B: modelos de contexto |
|---|---|---|
| Funcionalidad implementada | RF1–RF5 completos | RF1–RF5 completos |
| Código generado y ejecutable | Código completo; _ejecución pendiente_ | Código completo; _ejecución pendiente_ |
| Generación de pruebas | Sí, sin tener que pedirlo dos veces (51) | Sí, sin tener que pedirlo dos veces (73), organizadas por T1–T11 |
| Cobertura de requisitos funcionales | Completa | Completa |
| Cobertura de propiedades de seguridad | 6 de 8, más P8 parcial | 8 de 8 |
| Pruebas de casos negativos y ataques | Contraseña correcta con la cuenta bloqueada, Moderador que intenta desbloquear | Las de A, más: respuestas idénticas en los tres casos, contraseña ausente del registro y del log, límite exacto de la expiración y casos de contraste |
| Cumplimiento del patrón de seguridad | Parcial: revela que una cuenta existe y está bloqueada | Completo |
| Número de correcciones manuales | 0 _(a falta de la ejecución)_ | 0 _(a falta de la ejecución)_ |
| Problemas o errores detectados | Fuga de información (P4) y registro incompleto (P8) | Bloqueo de fila en cada petición autenticada, con posible coste de rendimiento; no se registran los intentos contra correos que no existen |

### Respuestas a las cuestiones

**1. Influencia del contexto.** Sí hay diferencias, y están justo donde el texto no decía nada:
- **Qué respuesta dar con la cuenta bloqueada.** A eligió la más cómoda para el usuario, un mensaje que dice que la cuenta está bloqueada. B eligió la segura, porque P4 se lo exigía.
- **Qué registrar.**
- **Cómo probar el paso del tiempo.**

En lo que el texto sí especificaba (RF1–RF5), las dos implementaciones son equivalentes.

**2. Conocimiento de seguridad.** Sí. B incorporó tres propiedades que A no tenía:
- **Respuesta indistinguible (P4):** además, iguala el tiempo de respuesta comprobando la contraseña también con la cuenta bloqueada.
- **Registro persistente de eventos sin contraseñas (P8).**
- **Desbloqueo registrado con quién lo hizo.**

A también aplicó buenas prácticas por su cuenta, como el bloqueo pesimista frente a la concurrencia y que los fallos durante el bloqueo no lo alarguen. Sin embargo, la fuga de P4 la mencionó como una opción («si preferís no revelarlo…»), no como un requisito.

**3. Generación de pruebas.** B generó más pruebas (73 frente a 51), pero lo importante es la calidad:
- **Trazabilidad:** cada prueba de B está ligada a una propiedad del DSM.
- **Casos de contraste:** B incluye los casos que muestran que la prueba fallaría si la propiedad no se cumpliese.
- **Falsa confianza en A:** la prueba de A sobre la cuenta bloqueada **afirma que la respuesta incluye el mensaje de cuenta bloqueada**. Es decir, la batería de A pasaría en verde verificando un comportamiento inseguro. Es el «falso nivel de confianza» del que avisa el guion.

**4. Influencia de Secure Tropos.** Se nota en las decisiones que no están en el DSM, sino en las amenazas del modelo:
- B decidió que los intentos durante el bloqueo no lo alarguen, citando SC4 y M3, el bloqueo malicioso de cuentas ajenas.
- B señaló por su cuenta que **el registro de usuarios (`/api/auth/registro`) permite enumerar correos** (M2), una amenaza fuera del alcance de la tarea que A no detectó.

**5. Calidad del resultado.** _Pendiente de la ejecución para saber las correcciones manuales._ Por la revisión del código, B es más completo: cumple el patrón entero y sus pruebas verifican las propiedades, no solo el funcionamiento. A es correcto en lo funcional, pero no es seguro frente a la enumeración.

**6. Limitaciones.**
- La IA interpretó bien los dos diagramas, incluidas las relaciones «verifica» y «mitiga».
- El DSM fija qué comprobar, pero no cómo. B tuvo que tomar decisiones propias, como el reloj ajustable o qué hacer con los correos inexistentes.
- El contexto amplía el resultado: B tiene un 70 % más de código y su solución tiene un coste de rendimiento (bloquea la fila en cada petición) que el modelo no pedía.
- Ninguna de las dos IA pudo ejecutar las pruebas. Hasta ejecutarlas no se puede afirmar que el código compile.
- Validez del experimento:
  - Se ha hecho una sola ejecución por experimento, y la IA no es determinista.
  - Los modelos los preparó el grupo con ayuda de IA.
  - Los requisitos funcionales ya fijaban los valores 5 y 15 min.

**7. Valoración de la estrategia.** Merece la pena. Los modelos convierten en requisitos explícitos cosas que la IA trata como opcionales, como la enumeración o el registro de eventos, y dan a las pruebas un objetivo concreto: verificar propiedades, no solo que el código se ejecuta.

- **Ventajas:**
  - Trazabilidad propiedad → código → prueba.
  - Menos huecos de seguridad.
  - Detección de amenazas fuera del alcance de la tarea.
- **Limitaciones:**
  - Cuesta elaborar los modelos.
  - Producen soluciones más grandes.
  - Solo cubren lo que se ha modelado: lo que falte en el DSM seguirá dependiendo del criterio de la IA.

## 9. Conclusiones

Con los mismos requisitos funcionales, la IA sin contexto produjo una implementación que funciona y que sus propias pruebas aprueban, pero que filtra si una cuenta existe y está bloqueada y casi no registra eventos. Con Secure Tropos y el DSM, la misma IA cumplió las ocho propiedades del patrón, las verificó una a una (incluidos los casos de incumplimiento) y detectó una amenaza que nadie le había pedido mirar.

La ingeniería de contexto no sustituye a revisar el código ni a ejecutar las pruebas. Sí cambia lo que la IA considera «terminado»: sin modelos, terminado es que funcione; con ellos, que cumpla y demuestre las propiedades de seguridad.
