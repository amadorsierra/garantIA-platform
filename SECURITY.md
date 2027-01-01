# Seguridad

## Versiones con soporte

GarantIA está en una versión inicial, sin versiones publicadas. Solo se corrigen fallos de seguridad en la rama `main`.

| Versión | Soporte |
|---|---|
| `main` | ✅ |
| Forks y commits anteriores | ❌ |

**No es apta para producción.** La API usa HTTP Basic, que envía la contraseña en cada petición. Si la expones fuera de tu equipo, hazlo solo con HTTPS.

## Cómo avisar de una vulnerabilidad

**No abras una issue, un pull request ni una conversación pública.** Avisa en privado desde GitHub:

1. Entra en la pestaña [Security](https://github.com/amadorsierra/garantIA-platform/security) del repositorio.
2. Pulsa **Report a vulnerability**, o abre directamente el [formulario privado](https://github.com/amadorsierra/garantIA-platform/security/advisories/new).
3. Explica:
   - qué fallo es y qué permitiría hacer;
   - los pasos para reproducirlo;
   - el commit, el rol de la cuenta y la configuración que has usado;
   - una posible solución, si se te ocurre.
4. Envíalo. Solo lo verán los administradores del repositorio y las personas que ellos añadan.

Prueba siempre en tu propia instalación y con datos inventados. No incluyas datos personales reales ni claves en el aviso.

## Zonas más importantes

- **Control de acceso** (`seguridad`, `admin`): hacer algo sin el permiso necesario o cambiar de rol sin ser administrador.
- **Cuentas** (`usuario`): registro, inicio de sesión y almacenamiento de contraseñas.
- **Datos personales** (`privacidad`): que un texto analizado se guarde o se muestre a otra persona.
- **IA** (`ia`, `similares`): que salgan datos personales que el detector sí reconoce, que se filtre la clave de DeepSeek o que un texto manipule la respuesta con consecuencias reales.
- **Dependencias** con vulnerabilidades que afecten a GarantIA.

## Qué hacemos después

1. **Acusamos recibo en un plazo de 5 días.**
2. Reproducimos el fallo y valoramos su gravedad. Si no lo consideramos una vulnerabilidad, te explicamos por qué.
3. Preparamos la corrección en privado, con dos revisiones, y te mantenemos al tanto.
4. La publicamos en `main` junto con un aviso de seguridad. Si quieres, aparecerá tu nombre.

Te pedimos que no lo hagas público hasta que esté corregido. El proyecto lo mantienen voluntarios, así que no podemos prometer un plazo fijo para la solución.

## Qué no es una vulnerabilidad

- **Las cuentas de demostración con la contraseña `Demo1234`.** Solo existen con el perfil `dev`, que es para desarrollar en local.
- **La base de datos local con usuario y contraseña `garantia`.** Son los valores de `backend/compose.yaml`, también para desarrollar.
- **Un dato personal que el detector no reconoce.** Es una limitación [conocida y medida](docs/hu-08/T5-evaluacion-deteccion.md). Usa el formulario [El detector no reconoce un texto](https://github.com/amadorsierra/garantIA-platform/issues/new?template=detector.yml), con un texto inventado.

Si alguna de esas cuentas apareciera **sin** el perfil `dev`, sí sería una vulnerabilidad: avísanos en privado.
