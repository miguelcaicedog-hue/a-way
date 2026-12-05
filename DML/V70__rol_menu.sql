CREATE TABLE rol_menu (
    id_rol_menu uuid NOT NULL,
    rol varchar(20) NOT NULL,
    codigo varchar(80) NOT NULL,
    tipo varchar(10) NOT NULL,
    habilitado boolean NOT NULL DEFAULT true,
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion varchar(80) NOT NULL,
    usuario_modificacion varchar(80) NOT NULL,
    estado varchar(20) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT rol_menu_rol_check CHECK (rol IN ('ADMINISTRATIVO', 'ASISTENTE')),
    CONSTRAINT rol_menu_tipo_check CHECK (tipo IN ('MENU', 'OPCION')),
    CONSTRAINT rol_menu_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO'))
) TABLESPACE ts_away;

CREATE UNIQUE INDEX rol_menu_pkey
    ON rol_menu (id_rol_menu) TABLESPACE ts_away;
ALTER TABLE rol_menu
    ADD CONSTRAINT rol_menu_pkey PRIMARY KEY USING INDEX rol_menu_pkey;

CREATE UNIQUE INDEX rol_menu_rol_codigo_key
    ON rol_menu (rol, codigo) TABLESPACE ts_away;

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
        ('menu:inicio', 'MENU'),
        ('opcion:inicio', 'OPCION'),
        ('menu:competencia', 'MENU'),
        ('opcion:ligas', 'OPCION'),
        ('opcion:ediciones', 'OPCION'),
        ('opcion:categorias', 'OPCION'),
        ('menu:inscripcion', 'MENU'),
        ('opcion:inscripciones', 'OPCION'),
        ('opcion:refuerzos', 'OPCION'),
        ('menu:club', 'MENU'),
        ('opcion:equipos', 'OPCION'),
        ('opcion:jugadores', 'OPCION'),
        ('menu:fixture', 'MENU'),
        ('opcion:grupos', 'OPCION'),
        ('opcion:fases', 'OPCION'),
        ('opcion:clasificacion', 'OPCION'),
        ('opcion:calendario', 'OPCION'),
        ('opcion:horarios', 'OPCION'),
        ('menu:jornada', 'MENU'),
        ('opcion:resultados', 'OPCION'),
        ('opcion:goles', 'OPCION'),
        ('opcion:tabla', 'OPCION'),
        ('opcion:suspensiones-jugador', 'OPCION'),
        ('menu:administracion', 'MENU'),
        ('menu:general', 'MENU'),
        ('opcion:canchas', 'OPCION'),
        ('opcion:arbitros', 'OPCION'),
        ('menu:disciplina', 'MENU'),
        ('opcion:sanciones-jugador', 'OPCION'),
        ('opcion:catalogo-tarjetas', 'OPCION'),
        ('opcion:suspensiones', 'OPCION'),
        ('menu:criterio-desempate', 'MENU'),
        ('opcion:desempate-goleadores', 'OPCION'),
        ('opcion:desempate-equipos', 'OPCION'),
        ('opcion:publicaciones', 'OPCION'),
        ('menu:seguridad', 'MENU'),
        ('opcion:cambio-clave', 'OPCION')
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
) AS origen;
