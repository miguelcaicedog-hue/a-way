DROP INDEX IF EXISTS jornadas_categoria_estado_idx;

CREATE INDEX jornadas_categoria_estado_fecha_idx
    ON jornadas (id_categoria, estado, fecha) TABLESPACE ts_away;
