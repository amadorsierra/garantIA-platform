-- Bloqueo de cuentas por intentos fallidos de inicio de sesión
-- intentos_fallidos: intentos fallidos consecutivos desde el último inicio de sesión correcto
-- bloqueada_hasta:   fin del bloqueo (NULL si la cuenta nunca se ha bloqueado o se ha desbloqueado)
ALTER TABLE usuarios
    ADD COLUMN intentos_fallidos INTEGER   NOT NULL DEFAULT 0,
    ADD COLUMN bloqueada_hasta   TIMESTAMP;
