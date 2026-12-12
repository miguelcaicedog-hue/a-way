ALTER TABLE formatos_publicacion
    ADD COLUMN color_descripcion_grupo varchar(7) NOT NULL DEFAULT '#FFFFFF',
    ADD COLUMN color_descripcion_categoria varchar(7) NOT NULL DEFAULT '#FFFFFF';
