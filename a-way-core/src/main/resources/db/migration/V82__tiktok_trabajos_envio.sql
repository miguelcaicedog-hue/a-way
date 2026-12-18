CREATE TABLE tiktok_trabajos_envio (
    id_tiktok_trabajo uuid NOT NULL,
    id_tiktok_carga uuid NOT NULL REFERENCES tiktok_cargas (id_tiktok_carga),
    id_liga uuid NOT NULL REFERENCES league (id),
    id_edicion uuid NOT NULL REFERENCES edition (id),
    estado_trabajo varchar(20) NOT NULL,
    ids_objetivo text,
    mensaje text,
    fecha_inicio timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_fin timestamptz,
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT tiktok_trabajos_envio_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO')),
    CONSTRAINT tiktok_trabajos_envio_estado_trabajo_check CHECK (
        estado_trabajo IN ('CORRIENDO', 'PAUSADO', 'CANCELADO', 'TERMINADO')
    )
) TABLESPACE ts_away;

CREATE UNIQUE INDEX tiktok_trabajos_envio_pkey
    ON tiktok_trabajos_envio (id_tiktok_trabajo) TABLESPACE ts_away;
ALTER TABLE tiktok_trabajos_envio
    ADD CONSTRAINT tiktok_trabajos_envio_pkey PRIMARY KEY USING INDEX tiktok_trabajos_envio_pkey;

CREATE UNIQUE INDEX tiktok_trabajos_envio_carga_activo_key
    ON tiktok_trabajos_envio (id_tiktok_carga)
    TABLESPACE ts_away
    WHERE estado <> 'ELIMINADO'
      AND estado_trabajo IN ('CORRIENDO', 'PAUSADO');

CREATE INDEX tiktok_trabajos_envio_estado_trabajo_idx
    ON tiktok_trabajos_envio (estado_trabajo)
    TABLESPACE ts_away
    WHERE estado <> 'ELIMINADO';
