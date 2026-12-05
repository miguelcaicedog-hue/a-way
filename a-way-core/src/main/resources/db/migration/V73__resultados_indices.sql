CREATE INDEX category_edition_estado_idx
    ON category (edition_id, estado) TABLESPACE ts_away;

CREATE INDEX jornadas_categoria_estado_idx
    ON jornadas (id_categoria, estado) TABLESPACE ts_away;

CREATE INDEX partidos_categoria_estado_fecha_idx
    ON partidos (id_categoria, estado, fecha) TABLESPACE ts_away;
