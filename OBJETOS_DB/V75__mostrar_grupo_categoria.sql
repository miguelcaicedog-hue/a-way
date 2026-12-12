ALTER TABLE formatos_publicacion
    ADD COLUMN mostrar_grupo boolean NOT NULL DEFAULT false,
    ADD COLUMN mostrar_categoria boolean NOT NULL DEFAULT false;
