DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
END $$;

ALTER TABLE formatos_publicacion
    ADD COLUMN familia_categoria_grupo varchar(40) NOT NULL DEFAULT 'Arial',
    ADD COLUMN tamano_categoria_grupo integer NOT NULL DEFAULT 18,
    ADD COLUMN color_categoria_grupo varchar(7) NOT NULL DEFAULT '#FFFFFF',
    ADD COLUMN negrita_categoria_grupo boolean NOT NULL DEFAULT true,
    ADD COLUMN cursiva_categoria_grupo boolean NOT NULL DEFAULT true,
    ADD COLUMN x_categoria_grupo integer NOT NULL DEFAULT 512,
    ADD COLUMN y_categoria_grupo integer NOT NULL DEFAULT 220;
