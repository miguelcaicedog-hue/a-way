ALTER TABLE team
    ADD COLUMN id_jornada_eliminacion uuid;

ALTER TABLE team
    ADD CONSTRAINT team_id_jornada_eliminacion_fk
    FOREIGN KEY (id_jornada_eliminacion) REFERENCES jornadas (id_jornada);
