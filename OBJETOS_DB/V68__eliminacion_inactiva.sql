ALTER TABLE edition
    ADD COLUMN estado varchar(20) NOT NULL DEFAULT 'ACTIVO';

ALTER TABLE edition
    ADD CONSTRAINT edition_estado_check CHECK (estado IN ('ACTIVO', 'INACTIVO', 'ELIMINADO'));

ALTER TABLE edition DROP CONSTRAINT edition_league_name_key;

CREATE UNIQUE INDEX edition_league_name_key
    ON edition (league_id, name)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO';

DROP INDEX grupos_categoria_nombre_key;
CREATE UNIQUE INDEX grupos_categoria_nombre_key
    ON grupos (id_categoria, nombre)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO';

DROP INDEX grupos_equipo_categoria_equipo_key;
CREATE UNIQUE INDEX grupos_equipo_categoria_equipo_key
    ON grupos_equipo (id_categoria, id_equipo)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO';

DROP INDEX fases_categoria_orden_key;
CREATE UNIQUE INDEX fases_categoria_orden_key
    ON fases (id_categoria, orden)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO';

DROP INDEX cruces_fase_orden_key;
CREATE UNIQUE INDEX cruces_fase_orden_key
    ON cruces (id_fase, orden)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO';

DROP INDEX cruces_posicion_local_key;
CREATE UNIQUE INDEX cruces_posicion_local_key
    ON cruces (id_categoria, id_grupo_local, posicion_local)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO' AND id_grupo_local IS NOT NULL;

DROP INDEX cruces_posicion_visita_key;
CREATE UNIQUE INDEX cruces_posicion_visita_key
    ON cruces (id_categoria, id_grupo_visita, posicion_visita)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO' AND id_grupo_visita IS NOT NULL;

DROP INDEX jornadas_categoria_numero_key;
CREATE UNIQUE INDEX jornadas_categoria_numero_key
    ON jornadas (id_categoria, numero)
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO';

DROP INDEX canchas_liga_descripcion_key;
CREATE UNIQUE INDEX canchas_liga_descripcion_key
    ON canchas (id_liga, lower(descripcion))
    TABLESPACE ts_away
    WHERE estado = 'ACTIVO';

DROP INDEX arbitros_liga_cedula_key;
CREATE UNIQUE INDEX arbitros_liga_cedula_key
    ON arbitros (id_liga, cedula)
    TABLESPACE ts_away
    WHERE cedula IS NOT NULL AND estado = 'ACTIVO';
