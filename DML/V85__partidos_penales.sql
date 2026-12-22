ALTER TABLE partidos ADD COLUMN penales_local INTEGER;
ALTER TABLE partidos ADD COLUMN penales_visita INTEGER;

ALTER TABLE partidos
    ADD CONSTRAINT partidos_penales_local_check CHECK (penales_local IS NULL OR penales_local >= 0);

ALTER TABLE partidos
    ADD CONSTRAINT partidos_penales_visita_check CHECK (penales_visita IS NULL OR penales_visita >= 0);
