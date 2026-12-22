DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
    IF NOT EXISTS (
        SELECT 1
        FROM league
        WHERE id = '4c1574fd-829b-46e2-9d40-85aed8ac28e3'
    ) THEN
        RAISE EXCEPTION 'No existe la liga LIGA DE FÚTBOL 6 CHONGON CITY';
    END IF;
END $$;

ALTER TABLE rol_menu
    ADD COLUMN id_liga uuid;

UPDATE rol_menu
SET id_liga = '4c1574fd-829b-46e2-9d40-85aed8ac28e3'
WHERE id_liga IS NULL;

ALTER TABLE rol_menu
    ALTER COLUMN id_liga SET NOT NULL;

ALTER TABLE rol_menu
    ADD CONSTRAINT rol_menu_liga_fkey FOREIGN KEY (id_liga) REFERENCES league (id);

DROP INDEX rol_menu_rol_codigo_key;

CREATE UNIQUE INDEX rol_menu_liga_rol_codigo_key
    ON rol_menu (id_liga, rol, codigo) TABLESPACE ts_away;

CREATE INDEX rol_menu_liga_idx
    ON rol_menu (id_liga) TABLESPACE ts_away;
