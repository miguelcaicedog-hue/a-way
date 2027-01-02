DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
END $$;

CREATE TABLE rol_funcionalidad_segundo_factor (
    id_rol_funcionalidad_segundo_factor uuid NOT NULL,
    id_liga uuid,
    rol varchar(20) NOT NULL,
    codigo varchar(80) NOT NULL,
    opcion varchar(40) NOT NULL,
    exigido boolean NOT NULL DEFAULT false,
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT rol_funcionalidad_segundo_factor_rol_check CHECK (rol IN ('MASTER', 'ADMINISTRATIVO', 'ASISTENTE')),
    CONSTRAINT rol_funcionalidad_segundo_factor_liga_check CHECK (
        (rol = 'MASTER' AND id_liga IS NULL)
        OR (rol IN ('ADMINISTRATIVO', 'ASISTENTE') AND id_liga IS NOT NULL)
    ),
    CONSTRAINT rol_funcionalidad_segundo_factor_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO')),
    CONSTRAINT rol_funcionalidad_segundo_factor_liga_fkey FOREIGN KEY (id_liga) REFERENCES league (id)
) TABLESPACE ts_away;

CREATE UNIQUE INDEX rol_funcionalidad_segundo_factor_pkey
    ON rol_funcionalidad_segundo_factor (id_rol_funcionalidad_segundo_factor) TABLESPACE ts_away;
ALTER TABLE rol_funcionalidad_segundo_factor
    ADD CONSTRAINT rol_funcionalidad_segundo_factor_pkey PRIMARY KEY USING INDEX rol_funcionalidad_segundo_factor_pkey;

CREATE UNIQUE INDEX rol_funcionalidad_segundo_factor_liga_rol_codigo_key
    ON rol_funcionalidad_segundo_factor (id_liga, rol, codigo) TABLESPACE ts_away
    WHERE id_liga IS NOT NULL;

CREATE UNIQUE INDEX rol_funcionalidad_segundo_factor_master_codigo_key
    ON rol_funcionalidad_segundo_factor (rol, codigo) TABLESPACE ts_away
    WHERE id_liga IS NULL;

CREATE INDEX rol_funcionalidad_segundo_factor_liga_idx
    ON rol_funcionalidad_segundo_factor (id_liga) TABLESPACE ts_away;
