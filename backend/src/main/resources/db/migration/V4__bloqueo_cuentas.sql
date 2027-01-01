-- Bloqueo de cuentas por intentos fallidos de inicio de sesión (patrón Account Lockout)

-- P1 · Intentos fallidos consecutivos de cada cuenta
-- P2 · Hasta cuándo está bloqueada la cuenta (NULL = no bloqueada)
ALTER TABLE usuarios
    ADD COLUMN intentos_fallidos INTEGER   NOT NULL DEFAULT 0,
    ADD COLUMN bloqueada_hasta   TIMESTAMP NULL,
    ADD CONSTRAINT ck_usuarios_intentos_fallidos CHECK (intentos_fallidos >= 0);

-- P8 · Registro de eventos de seguridad. Nunca guarda contraseñas.
-- Guarda el correo y no una clave ajena, como auditoria_roles, para conservar el registro
-- aunque la cuenta se borre más adelante.
CREATE TABLE eventos_seguridad (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo          VARCHAR(40)  NOT NULL,
    usuario_id    BIGINT       NOT NULL,
    email_usuario VARCHAR(254) NOT NULL,
    realizado_por VARCHAR(254) NULL,
    fecha         TIMESTAMP    NOT NULL,
    CONSTRAINT ck_eventos_seguridad_tipo
        CHECK (tipo IN ('INTENTO_FALLIDO', 'BLOQUEO', 'ACCESO_RECHAZADO_BLOQUEO', 'DESBLOQUEO'))
);

CREATE INDEX idx_eventos_seguridad_fecha ON eventos_seguridad (fecha DESC);
CREATE INDEX idx_usuarios_bloqueada_hasta ON usuarios (bloqueada_hasta) WHERE bloqueada_hasta IS NOT NULL;
