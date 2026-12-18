CREATE TABLE tiktok_cargas (
    id_tiktok_carga uuid NOT NULL,
    id_liga uuid NOT NULL REFERENCES league (id),
    id_edicion uuid NOT NULL REFERENCES edition (id),
    descripcion text NOT NULL,
    ruta_escaneo varchar(1024),
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT tiktok_cargas_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO'))
) TABLESPACE ts_away;

CREATE UNIQUE INDEX tiktok_cargas_pkey
    ON tiktok_cargas (id_tiktok_carga) TABLESPACE ts_away;
ALTER TABLE tiktok_cargas
    ADD CONSTRAINT tiktok_cargas_pkey PRIMARY KEY USING INDEX tiktok_cargas_pkey;

CREATE INDEX tiktok_cargas_liga_edicion_fecha_idx
    ON tiktok_cargas (id_liga, id_edicion, fecha_creacion DESC)
    TABLESPACE ts_away
    WHERE estado <> 'ELIMINADO';

ALTER TABLE tiktok_videos_cola
    ADD COLUMN id_tiktok_carga uuid,
    ADD COLUMN id_edicion uuid;

-- Asigna la edición más reciente de cada liga a videos existentes (cualquier estado).
UPDATE tiktok_videos_cola v
SET id_edicion = e.id
FROM (
    SELECT DISTINCT ON (league_id) id, league_id
    FROM edition
    ORDER BY league_id, CASE WHEN estado = 'ACTIVO' THEN 0 ELSE 1 END, starts_on DESC, id DESC
) e
WHERE v.id_liga = e.league_id
  AND v.id_edicion IS NULL;

-- Cargas de backfill: un grupo por liga + edición + día de creación.
WITH grupos AS (
    SELECT
        gen_random_uuid() AS id_tiktok_carga,
        v.id_liga,
        v.id_edicion,
        COALESCE(
            NULLIF(TRIM(MAX(v.descripcion)), ''),
            'Carga migrada'
        ) AS descripcion,
        MAX(v.ruta_archivo) AS ruta_ejemplo,
        MIN(v.fecha_creacion) AS fecha_creacion,
        MAX(v.fecha_modificacion) AS fecha_modificacion,
        MIN(v.usuario_creacion) AS usuario_creacion,
        MAX(v.usuario_modificacion) AS usuario_modificacion,
        DATE(v.fecha_creacion AT TIME ZONE 'UTC') AS dia
    FROM tiktok_videos_cola v
    WHERE v.estado <> 'ELIMINADO'
      AND v.id_edicion IS NOT NULL
      AND v.id_tiktok_carga IS NULL
    GROUP BY v.id_liga, v.id_edicion, DATE(v.fecha_creacion AT TIME ZONE 'UTC')
),
insertadas AS (
    INSERT INTO tiktok_cargas (
        id_tiktok_carga,
        id_liga,
        id_edicion,
        descripcion,
        ruta_escaneo,
        fecha_creacion,
        fecha_modificacion,
        usuario_creacion,
        usuario_modificacion,
        estado
    )
    SELECT
        g.id_tiktok_carga,
        g.id_liga,
        g.id_edicion,
        g.descripcion,
        CASE
            WHEN g.ruta_ejemplo LIKE '%\%' THEN regexp_replace(g.ruta_ejemplo, '\\[^\\]+$', '')
            WHEN g.ruta_ejemplo LIKE '%/%' THEN regexp_replace(g.ruta_ejemplo, '/[^/]+$', '')
            ELSE g.ruta_ejemplo
        END,
        g.fecha_creacion,
        g.fecha_modificacion,
        g.usuario_creacion,
        g.usuario_modificacion,
        'ACTIVO'
    FROM grupos g
    RETURNING id_tiktok_carga, id_liga, id_edicion, fecha_creacion
)
UPDATE tiktok_videos_cola v
SET id_tiktok_carga = i.id_tiktok_carga
FROM insertadas i
WHERE v.id_liga = i.id_liga
  AND v.id_edicion = i.id_edicion
  AND v.estado <> 'ELIMINADO'
  AND v.id_tiktok_carga IS NULL
  AND DATE(v.fecha_creacion AT TIME ZONE 'UTC') = DATE(i.fecha_creacion AT TIME ZONE 'UTC');

-- Videos de ligas sin ninguna edición: inútiles para el nuevo alcance.
DELETE FROM tiktok_videos_cola
WHERE id_edicion IS NULL;

ALTER TABLE tiktok_videos_cola
    ALTER COLUMN id_edicion SET NOT NULL;

ALTER TABLE tiktok_videos_cola
    ADD CONSTRAINT tiktok_videos_cola_carga_fk
        FOREIGN KEY (id_tiktok_carga) REFERENCES tiktok_cargas (id_tiktok_carga),
    ADD CONSTRAINT tiktok_videos_cola_edicion_fk
        FOREIGN KEY (id_edicion) REFERENCES edition (id);

DROP INDEX IF EXISTS tiktok_videos_cola_liga_hash_key;

CREATE UNIQUE INDEX tiktok_videos_cola_liga_edicion_hash_key
    ON tiktok_videos_cola (id_liga, id_edicion, hash_archivo)
    TABLESPACE ts_away
    WHERE estado <> 'ELIMINADO';

CREATE INDEX tiktok_videos_cola_carga_idx
    ON tiktok_videos_cola (id_tiktok_carga)
    TABLESPACE ts_away;

CREATE INDEX tiktok_videos_cola_liga_edicion_idx
    ON tiktok_videos_cola (id_liga, id_edicion)
    TABLESPACE ts_away
    WHERE estado <> 'ELIMINADO';
