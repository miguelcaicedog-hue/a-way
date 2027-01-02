DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
END $$;

ALTER TABLE suscripciones_pendientes
    ADD COLUMN telefono varchar(30);

ALTER TABLE suscripciones
    ADD COLUMN telefono varchar(30);
