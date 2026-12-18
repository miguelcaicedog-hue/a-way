ALTER TABLE tiktok_videos_cola
    ADD COLUMN estado_remoto_tiktok varchar(40);

COMMENT ON COLUMN tiktok_videos_cola.estado_remoto_tiktok IS
    'Estado reportado por TikTok via publish/status/fetch (SEND_TO_USER_INBOX, PUBLISH_COMPLETE, FAILED, ...)';
