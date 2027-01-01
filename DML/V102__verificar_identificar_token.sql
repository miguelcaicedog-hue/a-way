-- Verificación temporal: un correo pendiente debe pedir TOKEN en el login.
INSERT INTO USUARIOS_PENDIENTES (
    ID_USUARIO_PENDIENTE,
    ID_LIGA,
    CORREO,
    ROL,
    HASH_TOKEN,
    FECHA_VENCE_TOKEN,
    USUARIO_CREACION,
    USUARIO_MODIFICACION,
    ESTADO
) VALUES (
    '99999999-9999-9999-9999-999999999901',
    '11111111-1111-1111-1111-111111111111',
    'invitado.verificacion@away.local',
    'ASISTENTE',
    'hash-verificacion',
    CURRENT_TIMESTAMP - INTERVAL '1 hour',
    'verificacion',
    'verificacion',
    'ACTIVO'
);

DELETE FROM USUARIOS_PENDIENTES
WHERE ID_USUARIO_PENDIENTE = '99999999-9999-9999-9999-999999999901';
