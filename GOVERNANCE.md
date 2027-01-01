# Gobernanza de GarantIA

Este documento explica quién decide en GarantIA y cómo. Los motivos del modelo están en [`governance-and-sustainability.md`](docs/open-source/governance-and-sustainability.md) y los nombres, en el [plan de lanzamiento](docs/open-source/open-source-launch-plan.md).

## Modelo

GarantIA lo dirige un **comité de dirección** (*steering committee*) de tres personas, una por cada área principal: backend, frontend y pruebas. Así las decisiones no dependen de una sola persona.

El comité decide las prioridades, los cambios importantes y cuándo se publica una versión. Sus decisiones quedan escritas en GitHub, en la issue o el pull request correspondiente.

## Roles

| Rol | Quién | Qué hace |
|---|---|---|
| **Colaborador** | Cualquier persona que participe | Abre issues, envía pull requests y comenta los de los demás |
| **Mantenedor** | Los miembros del comité y quienes el comité nombre | Revisa, aprueba y fusiona pull requests |
| **Comité de dirección** | Amador Sierra, backend y seguridad ([@amadorsierra](https://github.com/amadorsierra))<br>Tomás Soler, frontend ([@TomasSolerG](https://github.com/TomasSolerG))<br>José Ruiz, pruebas ([@joseruuiz4](https://github.com/joseruuiz4)) | Decide prioridades y versiones, resuelve desacuerdos y se turna cada semana para revisar las issues nuevas |
| **Administradores del repositorio** | Amador Sierra y Tomás Soler, con 2FA | Gestionan los permisos, la protección de `main` y los ajustes de seguridad |
| **Responsables del código de conducta** | Carlos Rodríguez ([@carlosrodriguezmartin2004](https://github.com/carlosrodriguezmartin2004))<br>Fabián González ([@fabigs5](https://github.com/fabigs5)) | Reciben y resuelven las denuncias. No pueden estar en el comité |

Un colaborador habitual puede llegar a ser mantenedor o miembro del comité. Lo decide el comité.

## Cómo se aceptan los cambios

Todo cambio entra por pull request, con el CI en verde:

- **Una aprobación** de un mantenedor distinto del autor, en cualquier pull request.
- **Dos aprobaciones**, de personas distintas del autor, en las zonas sensibles: seguridad, cuentas, roles, datos personales, IA y dependencias.

La lista exacta de zonas y los demás requisitos están en [CONTRIBUTING.md](CONTRIBUTING.md#requisitos-para-fusionar). [CODEOWNERS](.github/CODEOWNERS) asigna quién revisa cada parte.

## Desacuerdos

1. **Consenso.** Primero se busca un acuerdo en la propia issue o pull request. Se valoran la utilidad, el esfuerzo, la seguridad y el mantenimiento.
2. **Votación.** Si no hay acuerdo en una semana, vota el comité. Decide por mayoría y tienen que participar al menos dos miembros.
3. **Empate.** Se mantiene lo que hay hasta tener más información.

**Nunca se acepta un cambio con un riesgo de seguridad o privacidad sin resolver**, aunque tenga mayoría.

La decisión y sus motivos se escriben en la issue o el pull request.

## Si un mantenedor se va

Para que el proyecto no dependa de una sola persona (el llamado *bus factor*):

- Hay siempre **al menos dos administradores**, cada uno con su cuenta y con 2FA.
- La instalación, la configuración y las pruebas están documentadas.
- Las revisiones se cruzan, para que más de una persona conozca cada parte.

Cuando alguien se va:

1. Cuenta lo que sabe a quien le sustituye y deja por escrito lo que falte.
2. Se reparten sus tareas pendientes.
3. Se le retiran los permisos que ya no necesite.
4. Si era del comité o administrador, el comité nombra a otra persona.

Si se va sin avisar, los demás mantenedores asumen de forma temporal lo más urgente.

Si no quedan personas suficientes, se reduce el alcance y se buscan nuevos mantenedores. Si no aparece nadie, se avisa en el README y se archiva el repositorio.

## Revisión del comité

La composición del comité se revisa **cada tres meses**. Además, al terminar la asignatura se confirma quién sigue en el proyecto.

Los cambios en este documento se hacen por pull request y los aprueba el comité.

## Sostenibilidad

GarantIA se mantiene con trabajo voluntario y tiene un coste bajo: cualquiera puede instalarla en su propio entorno, sin depender de un servidor nuestro. Si el proyecto crece, se podrían aceptar donaciones y patrocinios.

- Los patrocinadores **no tienen acceso a los datos de los usuarios**.
- Los patrocinadores **no tienen prioridad en las decisiones**.
- Si se recibe dinero, se publica un resumen de ingresos y gastos.
- Antes de contratar un servicio de pago, se estima el coste y se acuerda quién lo asume.
