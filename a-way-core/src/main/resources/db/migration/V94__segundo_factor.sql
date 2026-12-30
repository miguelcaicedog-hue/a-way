-- Segundo factor TOTP opcional (1:1 con app_user) y códigos de respaldo.
-- Sin DELETE físico: la baja marca activo = false y los códigos INACTIVO o ELIMINADO.

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
END $$;

CREATE TABLE segundo_factor (
    id_segundo_factor uuid NOT NULL,
    id_usuario uuid NOT NULL,
    secreto_cifrado bytea,
    secreto_pendiente bytea,
    activo boolean NOT NULL DEFAULT false,
    ultimo_paso_usado bigint,
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT segundo_factor_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO')),
    CONSTRAINT segundo_factor_activo_secreto_check CHECK (activo IS FALSE OR secreto_cifrado IS NOT NULL),
    CONSTRAINT segundo_factor_usuario_fkey FOREIGN KEY (id_usuario) REFERENCES app_user (id)
) TABLESPACE ts_away;

CREATE UNIQUE INDEX segundo_factor_pkey
    ON segundo_factor (id_segundo_factor) TABLESPACE ts_away;
ALTER TABLE segundo_factor
    ADD CONSTRAINT segundo_factor_pkey PRIMARY KEY USING INDEX segundo_factor_pkey;

CREATE UNIQUE INDEX segundo_factor_usuario_key
    ON segundo_factor (id_usuario) TABLESPACE ts_away;

CREATE TABLE codigo_respaldo_segundo_factor (
    id_codigo_respaldo uuid NOT NULL,
    id_segundo_factor uuid NOT NULL,
    hash_codigo varchar(255) NOT NULL,
    usado boolean NOT NULL DEFAULT false,
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT codigo_respaldo_segundo_factor_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO')),
    CONSTRAINT codigo_respaldo_segundo_factor_fkey FOREIGN KEY (id_segundo_factor) REFERENCES segundo_factor (id_segundo_factor)
) TABLESPACE ts_away;

CREATE UNIQUE INDEX codigo_respaldo_segundo_factor_pkey
    ON codigo_respaldo_segundo_factor (id_codigo_respaldo) TABLESPACE ts_away;
ALTER TABLE codigo_respaldo_segundo_factor
    ADD CONSTRAINT codigo_respaldo_segundo_factor_pkey PRIMARY KEY USING INDEX codigo_respaldo_segundo_factor_pkey;

CREATE INDEX codigo_respaldo_segundo_factor_sf_idx
    ON codigo_respaldo_segundo_factor (id_segundo_factor) TABLESPACE ts_away;

CREATE INDEX codigo_respaldo_segundo_factor_activo_idx
    ON codigo_respaldo_segundo_factor (id_segundo_factor) TABLESPACE ts_away
    WHERE estado = 'ACTIVO' AND usado IS FALSE;
