DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
END $$;

ALTER TABLE formatos_publicacion
    ALTER COLUMN familia_categoria_grupo SET DEFAULT 'Arial Black',
    ALTER COLUMN tamano_categoria_grupo SET DEFAULT 28,
    ALTER COLUMN y_categoria_grupo SET DEFAULT 188;

UPDATE formatos_publicacion
SET familia_categoria_grupo = 'Arial Black',
    tamano_categoria_grupo = 28,
    y_categoria_grupo = 188
WHERE familia_categoria_grupo = 'Arial'
  AND tamano_categoria_grupo = 18
  AND y_categoria_grupo = 220;
