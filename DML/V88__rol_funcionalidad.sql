DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
END $$;

CREATE TABLE rol_funcionalidad (
    id_rol_funcionalidad uuid NOT NULL,
    id_liga uuid NOT NULL,
    rol varchar(20) NOT NULL,
    codigo varchar(80) NOT NULL,
    opcion varchar(40) NOT NULL,
    habilitado boolean NOT NULL DEFAULT true,
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT rol_funcionalidad_rol_check CHECK (rol IN ('ADMINISTRATIVO', 'ASISTENTE')),
    CONSTRAINT rol_funcionalidad_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO')),
    CONSTRAINT rol_funcionalidad_liga_fkey FOREIGN KEY (id_liga) REFERENCES league (id)
) TABLESPACE ts_away;

CREATE UNIQUE INDEX rol_funcionalidad_pkey
    ON rol_funcionalidad (id_rol_funcionalidad) TABLESPACE ts_away;
ALTER TABLE rol_funcionalidad
    ADD CONSTRAINT rol_funcionalidad_pkey PRIMARY KEY USING INDEX rol_funcionalidad_pkey;

CREATE UNIQUE INDEX rol_funcionalidad_liga_rol_codigo_key
    ON rol_funcionalidad (id_liga, rol, codigo) TABLESPACE ts_away;

CREATE INDEX rol_funcionalidad_liga_idx
    ON rol_funcionalidad (id_liga) TABLESPACE ts_away;
