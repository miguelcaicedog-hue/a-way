DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
END $$;

ALTER TABLE pagos_suscripcion DROP CONSTRAINT pagos_suscripcion_metodo_check;
ALTER TABLE pagos_suscripcion
    ADD CONSTRAINT pagos_suscripcion_metodo_check CHECK (metodo_pago IN ('TRANSFERENCIA', 'EFECTIVO'));

ALTER TABLE pagos_suscripcion
    ALTER COLUMN recibo DROP NOT NULL,
    ALTER COLUMN recibo_tipo DROP NOT NULL,
    ALTER COLUMN recibo_nombre DROP NOT NULL;

ALTER TABLE suscripciones DROP CONSTRAINT suscripciones_metodo_check;
ALTER TABLE suscripciones
    ADD CONSTRAINT suscripciones_metodo_check CHECK (metodo_pago IN ('TRANSFERENCIA', 'EFECTIVO'));
