-- Repara checksum de V78 (aplicada manualmente con checksum NULL).
UPDATE flyway_schema_history
SET checksum = 419539290
WHERE version = '78'
  AND checksum IS NULL;
