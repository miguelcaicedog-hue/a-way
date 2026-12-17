CREATE TABLE tiktok_videos_cola (
    id_tiktok_video uuid NOT NULL,
    id_liga uuid NOT NULL REFERENCES league (id),
    ruta_archivo varchar(1024) NOT NULL,
    nombre_archivo varchar(260) NOT NULL,
    hash_archivo varchar(64) NOT NULL,
    descripcion text,
    tamano_bytes bigint,
    estado_tiktok varchar(30) NOT NULL DEFAULT 'PENDIENTE',
    fecha_envio timestamptz,
    fecha_publicado_app timestamptz,
    publish_id varchar(80),
    mensaje_error text,
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT tiktok_videos_cola_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO')),
    CONSTRAINT tiktok_videos_cola_estado_tiktok_check CHECK (
        estado_tiktok IN ('PENDIENTE', 'EN_BORRADOR', 'PUBLICADO_EN_APP', 'ERROR')
    )
) TABLESPACE ts_away;

CREATE UNIQUE INDEX tiktok_videos_cola_pkey
    ON tiktok_videos_cola (id_tiktok_video) TABLESPACE ts_away;
ALTER TABLE tiktok_videos_cola
    ADD CONSTRAINT tiktok_videos_cola_pkey PRIMARY KEY USING INDEX tiktok_videos_cola_pkey;

CREATE UNIQUE INDEX tiktok_videos_cola_liga_hash_key
    ON tiktok_videos_cola (id_liga, hash_archivo)
    TABLESPACE ts_away
    WHERE estado <> 'ELIMINADO';

CREATE INDEX tiktok_videos_cola_liga_idx
    ON tiktok_videos_cola (id_liga)
    TABLESPACE ts_away;

CREATE INDEX tiktok_videos_cola_liga_estado_tiktok_idx
    ON tiktok_videos_cola (id_liga, estado_tiktok)
    TABLESPACE ts_away
    WHERE estado <> 'ELIMINADO';

CREATE TABLE tiktok_oauth_token (
    id_tiktok_token uuid NOT NULL,
    id_liga uuid NOT NULL REFERENCES league (id),
    open_id varchar(120) NOT NULL,
    display_name varchar(160),
    username varchar(120),
    avatar_url varchar(512),
    access_token text NOT NULL,
    refresh_token text NOT NULL,
    expires_at timestamptz NOT NULL,
    scopes varchar(260),
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT tiktok_oauth_token_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO'))
) TABLESPACE ts_away;

CREATE UNIQUE INDEX tiktok_oauth_token_pkey
    ON tiktok_oauth_token (id_tiktok_token) TABLESPACE ts_away;
ALTER TABLE tiktok_oauth_token
    ADD CONSTRAINT tiktok_oauth_token_pkey PRIMARY KEY USING INDEX tiktok_oauth_token_pkey;

CREATE UNIQUE INDEX tiktok_oauth_token_liga_activa_key
    ON tiktok_oauth_token (id_liga)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO';

CREATE INDEX tiktok_oauth_token_liga_idx
    ON tiktok_oauth_token (id_liga)
    TABLESPACE ts_away;

INSERT INTO rol_menu (
    id_rol_menu,
    rol,
    codigo,
    tipo,
    habilitado,
    usuario_creacion,
    usuario_modificacion
)
SELECT gen_random_uuid(),
       roles.rol,
       nodo.codigo,
       nodo.tipo,
       true,
       origen.username,
       origen.username
FROM (
    VALUES
        ('menu:publicaciones', 'MENU'),
        ('opcion:tiktok-videos', 'OPCION')
) AS nodo(codigo, tipo)
CROSS JOIN (
    VALUES ('ADMINISTRATIVO'), ('ASISTENTE')
) AS roles(rol)
CROSS JOIN (
    SELECT username
    FROM app_user
    WHERE master IS TRUE
    ORDER BY username
    LIMIT 1
) AS origen
WHERE EXISTS (SELECT 1 FROM app_user WHERE master IS TRUE)
  AND NOT EXISTS (
      SELECT 1 FROM rol_menu rm
      WHERE rm.rol = roles.rol AND rm.codigo = nodo.codigo
  );
