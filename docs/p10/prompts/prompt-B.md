Desarrolla la funcionalidad de bloqueo de cuentas por intentos fallidos de inicio de sesión para el sistema descrito a continuación, utilizando los dos modelos PlantUML adjuntos como fuentes de conocimiento adicionales. Implementa el código ejecutable completo (no pseudocódigo) y genera también las pruebas automatizadas necesarias.

El modelo Secure Tropos (`secure-tropos.puml`) describe las partes interesadas, sus objetivos, sus dependencias y los posibles objetivos maliciosos. Utiliza esta información para comprender qué necesita proteger el sistema y qué amenazas debe evitar.

El DSM (`security-dsm.puml`) describe el patrón de seguridad aplicable al dominio (Account Lockout), sus parámetros, las propiedades que debe cumplir la implementación y las pruebas necesarias para verificarlas. Utiliza este conocimiento para diseñar e implementar la funcionalidad.

Implementa la funcionalidad teniendo en cuenta los requisitos funcionales y los objetivos de seguridad identificados. Genera las pruebas automatizadas necesarias para verificar las propiedades especificadas en el DSM: deben comprobar el comportamiento esperado y los casos de incumplimiento de las propiedades de seguridad. No te limites a implementar las operaciones funcionales: asegúrate de que las propiedades de seguridad del patrón quedan reflejadas en el código y verificadas mediante pruebas.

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

## Modelo Secure Tropos (secure-tropos.puml)

```plantuml
@startuml secure-tropos
' Modelo Secure Tropos — GarantIA: inicio de sesión con bloqueo de cuentas
' Notación: actores = <<actor>>, objetivos = <<goal>>, objetivos blandos = <<softgoal>>,
' restricciones de seguridad = <<security constraint>>, actor malicioso = <<malicious actor>>,
' objetivos maliciosos = <<threat>>. Las flechas "depende" van del actor que depende (depender)
' al actor del que depende (dependee), con el elemento de la dependencia (dependum) en la etiqueta.

left to right direction
skinparam packageStyle rectangle
skinparam shadowing false
skinparam rectangle {
  BackgroundColor<<goal>> #E8F1FB
  BackgroundColor<<softgoal>> #F3EAFB
  BackgroundColor<<security constraint>> #E3F4E8
  BackgroundColor<<threat>> #FBE4E4
}

actor "Usuario registrado\n(Afectado / Ayudante / Moderador)" as Usuario <<actor>>
actor "Administrador" as Admin <<actor>>
actor "Organización GarantIA" as Org <<actor>>
actor "Atacante" as Atacante <<malicious actor>>

package "SUD: Módulo de autenticación de GarantIA\n(API REST, HTTP Basic, sin sesión)" as SUD {
  rectangle "G1 Autenticar a los usuarios\ncon correo y contraseña" as G1 <<goal>>
  rectangle "G2 Contabilizar los intentos\nfallidos de cada cuenta" as G2 <<goal>>
  rectangle "G3 Bloquear temporalmente la cuenta\nal superar el umbral de intentos" as G3 <<goal>>
  rectangle "G4 Permitir el desbloqueo\nautorizado de cuentas" as G4 <<goal>>
  rectangle "G5 Registrar los eventos\nde autenticación y bloqueo" as G5 <<goal>>

  rectangle "SC1 Solo se accede con credenciales\nválidas y cuenta no bloqueada" as SC1 <<security constraint>>
  rectangle "SC2 Limitar los intentos de\nautenticación por cuenta" as SC2 <<security constraint>>
  rectangle "SC3 Las respuestas no revelan si una\ncuenta existe o está bloqueada" as SC3 <<security constraint>>
  rectangle "SC4 El bloqueo expira solo y no impide\nindefinidamente el uso de la cuenta" as SC4 <<security constraint>>
  rectangle "SC5 Solo un Administrador puede\ndesbloquear una cuenta" as SC5 <<security constraint>>
  rectangle "SC6 Los eventos de seguridad quedan registrados\nsin guardar contraseñas" as SC6 <<security constraint>>
}

' --- Objetivos de las partes interesadas ---
rectangle "U1 Acceder a su cuenta\nde forma sencilla y segura" as U1 <<goal>>
rectangle "U2 Que nadie acceda\na su cuenta" as U2 <<softgoal>>
rectangle "A1 Proteger las cuentas\nde los usuarios" as A1 <<goal>>
rectangle "A2 Mantener la disponibilidad\ndel servicio" as A2 <<softgoal>>
rectangle "A3 Investigar accesos sospechosos" as A3 <<goal>>
rectangle "O1 Garantizar la confidencialidad de los\ncasos y datos personales (RGPD)" as O1 <<softgoal>>

Usuario -- U1
Usuario -- U2
Admin -- A1
Admin -- A2
Admin -- A3
Org -- O1

' --- Objetivos maliciosos (amenazas: no son requisitos) ---
rectangle "M1 Acceder a cuentas ajenas\nadivinando contraseñas (fuerza bruta)" as M1 <<threat>>
rectangle "M2 Descubrir qué correos\nestán registrados (enumeración)" as M2 <<threat>>
rectangle "M3 Bloquear cuentas ajenas\nprovocando fallos a propósito (DoS)" as M3 <<threat>>
rectangle "M4 Pasar desapercibido" as M4 <<threat>>
Atacante -- M1
Atacante -- M2
Atacante -- M3
Atacante -- M4

' --- Dependencias (depender -> dependum -> dependee) ---
Usuario --> SUD : depende de\n«autenticación de su cuenta» (G1)
Usuario --> SUD : depende de\n«protección frente a accesos no autorizados» (G2, G3)
Admin --> SUD : depende de\n«registro de eventos de seguridad» (G5)
Admin --> SUD : depende de\n«operación de desbloqueo» (G4)
SUD --> Admin : depende de\n«desbloqueo autorizado» (SC5)
Org --> SUD : depende de\n«confidencialidad de las cuentas» (SC1)
Usuario --> Admin : depende de\n«desbloqueo de su cuenta si lo necesita»

' --- Qué objetivo legítimo satisface cada objetivo del sistema ---
G1 ..> U1 : satisface
G3 ..> U2 : contribuye (+)
G3 ..> A1 : contribuye (+)
G4 ..> A2 : contribuye (+)
G5 ..> A3 : satisface
SC1 ..> O1 : contribuye (+)

' --- Restricciones que limitan los objetivos del sistema ---
SC1 ..> G1 : restringe
SC2 ..> G2 : restringe
SC2 ..> G3 : restringe
SC3 ..> G1 : restringe
SC3 ..> G3 : restringe
SC4 ..> G3 : restringe
SC5 ..> G4 : restringe
SC6 ..> G5 : restringe

' --- Amenazas que mitiga cada restricción ---
SC2 ..> M1 : mitiga
SC1 ..> M1 : mitiga
SC3 ..> M2 : mitiga
SC4 ..> M3 : mitiga
SC5 ..> M3 : mitiga
SC6 ..> M4 : mitiga

' --- Conflicto que hay que equilibrar ---
M3 ..> A2 : amenaza (-)
G3 ..> A2 : puede perjudicar (-)\nsi el bloqueo es permanente

@enduml
```

## Domain Security Model (security-dsm.puml)

```plantuml
@startuml security-dsm
' Domain Security Model (DSM) — Autenticación con contraseña en una API REST
' Patrón seleccionado: Account Lockout (bloqueo de cuentas)
' Elementos: <<SecurityPattern>> patrón, <<Parameter>> parámetros de configuración,
' <<SecurityProperty>> propiedades que debe cumplir la implementación,
' <<SecurityTest>> pruebas que verifican cada propiedad, <<Threat>> amenazas que mitiga.

skinparam shadowing false
skinparam classAttributeIconSize 0
hide empty methods
hide circle
left to right direction
skinparam class {
  BackgroundColor<<SecurityPattern>> #E8F1FB
  BackgroundColor<<Parameter>> #FFF4D6
  BackgroundColor<<SecurityProperty>> #E3F4E8
  BackgroundColor<<SecurityTest>> #F3EAFB
  BackgroundColor<<Threat>> #FBE4E4
}

package "Dominio: autenticación con correo y contraseña (API REST sin sesión)" {

  class "Account Lockout" as AL <<SecurityPattern>> {
    objetivo = "Limitar los intentos fallidos de autenticación para dificultar los ataques de fuerza bruta"
    ámbito = "Toda petición autenticada con correo y contraseña (HTTP Basic: cada petición es un intento)"
    fuera de ámbito = "MFA, CAPTCHA, limitación por dirección IP"
  }

  class "Umbral de intentos" as PU <<Parameter>> {
    nombre = umbral-intentos
    valor = 5 intentos fallidos consecutivos
    configurable = sí (no fijo en el código)
  }
  class "Duración del bloqueo" as PD <<Parameter>> {
    nombre = duracion-bloqueo
    valor = 15 minutos
    configurable = sí (no fijo en el código)
  }
  AL *-- PU
  AL *-- PD

  class "M1 Fuerza bruta sobre una cuenta" as M1 <<Threat>>
  class "M2 Enumeración de usuarios" as M2 <<Threat>>
  class "M3 Bloqueo malicioso de cuentas ajenas (DoS)" as M3 <<Threat>>
  class "M4 Ataques sin rastro" as M4 <<Threat>>
  AL ..> M1 : mitiga
  AL ..> M2 : mitiga
  AL ..> M3 : mitiga
  AL ..> M4 : mitiga

  class "P1 Recuento de fallos" as P1 <<SecurityProperty>> {
    El sistema contabiliza por cuenta los intentos
    fallidos consecutivos de autenticación.
  }
  class "P2 Bloqueo al alcanzar el umbral" as P2 <<SecurityProperty>> {
    Al alcanzar umbral-intentos fallos consecutivos,
    la cuenta queda bloqueada durante duracion-bloqueo.
  }
  class "P3 Sin acceso durante el bloqueo" as P3 <<SecurityProperty>> {
    Mientras la cuenta está bloqueada se rechaza todo acceso,
    también con la contraseña correcta.
  }
  class "P4 Respuesta indistinguible" as P4 <<SecurityProperty>> {
    Contraseña incorrecta, correo inexistente y cuenta bloqueada
    devuelven el mismo código HTTP y el mismo cuerpo:
    no se revela si la cuenta existe ni si está bloqueada.
  }
  class "P5 Bloqueo temporal" as P5 <<SecurityProperty>> {
    El bloqueo expira solo al pasar duracion-bloqueo;
    después la cuenta vuelve a admitir accesos.
  }
  class "P6 Desbloqueo autorizado" as P6 <<SecurityProperty>> {
    Solo un usuario con rol Administrador puede desbloquear
    una cuenta antes de que expire. El desbloqueo pone
    el contador de fallos a cero.
  }
  class "P7 Reinicio tras acceso correcto" as P7 <<SecurityProperty>> {
    Un acceso correcto con la cuenta no bloqueada
    pone el contador de fallos a cero.
  }
  class "P8 Registro de eventos" as P8 <<SecurityProperty>> {
    Se registran el intento fallido, el bloqueo, el acceso
    rechazado por bloqueo y el desbloqueo, con fecha,
    cuenta y tipo de evento. Nunca se registra la contraseña.
  }

  AL *-- P1
  AL *-- P2
  AL *-- P3
  AL *-- P4
  AL *-- P5
  AL *-- P6
  AL *-- P7
  AL *-- P8
  P2 ..> PU : usa
  P2 ..> PD : usa
  P5 ..> PD : usa

  class "T1" as T1 <<SecurityTest>> {
    Acción: umbral-intentos − 1 fallos y después contraseña correcta
    Esperado: la cuenta sigue habilitada y el acceso se acepta
  }
  class "T2" as T2 <<SecurityTest>> {
    Acción: umbral-intentos fallos consecutivos
    Esperado: la cuenta queda bloqueada
  }
  class "T3" as T3 <<SecurityTest>> {
    Acción: con la cuenta bloqueada, contraseña incorrecta
    Esperado: acceso rechazado
  }
  class "T4" as T4 <<SecurityTest>> {
    Acción: con la cuenta bloqueada, contraseña correcta
    Esperado: el acceso sigue rechazado
  }
  class "T5" as T5 <<SecurityTest>> {
    Acción: un Administrador desbloquea la cuenta bloqueada
    Esperado: la cuenta vuelve a admitir la contraseña correcta
  }
  class "T6" as T6 <<SecurityTest>> {
    Acción: un usuario sin rol Administrador intenta desbloquear
    Esperado: 403 y la cuenta sigue bloqueada
  }
  class "T7" as T7 <<SecurityTest>> {
    Acción: comparar respuestas de contraseña incorrecta,
    correo inexistente y cuenta bloqueada
    Esperado: mismo código HTTP y mismo cuerpo en los tres casos
  }
  class "T8" as T8 <<SecurityTest>> {
    Acción: bloquear la cuenta y avanzar el reloj más allá de duracion-bloqueo
    Esperado: la contraseña correcta vuelve a aceptarse
  }
  class "T9" as T9 <<SecurityTest>> {
    Acción: umbral − 1 fallos, acceso correcto, umbral − 1 fallos
    Esperado: la cuenta no se bloquea
  }
  class "T10" as T10 <<SecurityTest>> {
    Acción: provocar fallos, bloqueo, rechazo y desbloqueo; consultar el registro
    Esperado: aparecen los cuatro tipos de evento y ninguno contiene la contraseña
  }
  class "T11" as T11 <<SecurityTest>> {
    Acción: arrancar con otros valores de umbral-intentos y duracion-bloqueo
    Esperado: el bloqueo usa los valores configurados
  }

  T1 ..> P1 : verifica
  T2 ..> P2 : verifica
  T3 ..> P3 : verifica
  T4 ..> P3 : verifica
  T5 ..> P6 : verifica
  T6 ..> P6 : verifica
  T7 ..> P4 : verifica
  T8 ..> P5 : verifica
  T9 ..> P7 : verifica
  T10 ..> P8 : verifica
  T11 ..> PU : verifica
  T11 ..> PD : verifica

  P2 ..> M1 : mitiga
  P3 ..> M1 : mitiga
  P4 ..> M2 : mitiga
  P5 ..> M3 : mitiga
  P6 ..> M3 : mitiga
  P8 ..> M4 : mitiga
}

note bottom of AL
  Las pruebas deben comprobar las propiedades de seguridad,
  incluidos los casos en que se incumplen, no solo que el código se ejecuta.
end note

@enduml
```

## Entorno de trabajo

- El repositorio está en `/home/claude/p10/exp-b`. Trabaja solo dentro de esa carpeta: no leas ni modifiques nada fuera de ella.
- En este entorno no se puede ejecutar Maven porque no hay acceso al repositorio de dependencias. Escribe el código y las pruebas para que compilen y pasen con `./mvnw verify`, revisándolos con cuidado, porque se ejecutarán después.
- No hagas commits ni push.
- Al terminar, responde con: la lista de archivos creados o modificados, cada prueba automatizada con lo que comprueba, las decisiones de diseño y supuestos que hayas tomado, y cualquier cosa que no hayas podido hacer.
