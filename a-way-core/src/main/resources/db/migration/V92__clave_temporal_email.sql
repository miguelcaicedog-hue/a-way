DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_tablespace WHERE spcname = 'ts_away') THEN
        RAISE EXCEPTION 'No existe el tablespace ts_away';
    END IF;
END $$;

UPDATE app_user
SET email = lower(trim(email))
WHERE email IS NOT NULL
  AND email <> lower(trim(email));

ALTER TABLE app_user
    ADD COLUMN clave_temporal boolean NOT NULL DEFAULT false,
    ADD COLUMN fecha_vence_clave_temporal timestamptz;

CREATE UNIQUE INDEX app_user_email_key
    ON app_user (email) TABLESPACE ts_away
    WHERE email IS NOT NULL;
