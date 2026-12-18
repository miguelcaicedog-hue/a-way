ALTER TABLE tiktok_videos_cola
    DROP CONSTRAINT IF EXISTS tiktok_videos_cola_estado_tiktok_check;

ALTER TABLE tiktok_videos_cola
    ADD CONSTRAINT tiktok_videos_cola_estado_tiktok_check CHECK (
        estado_tiktok IN (
            'PENDIENTE',
            'EN_BORRADOR',
            'PUBLICADO_EN_APP',
            'ERROR',
            'ELIMINADO_EN_TIKTOK'
        )
    );
