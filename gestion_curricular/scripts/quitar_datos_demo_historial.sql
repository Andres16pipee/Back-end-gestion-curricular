-- Quita los datos de datos_demo_historial.sql (rangos reservados). No toca los demás datos.
START TRANSACTION;
DELETE FROM estadossolicitudes WHERE idfkSolicitud BETWEEN 2000 AND 2999;
DELETE FROM solicitudes_pazysalvo WHERE idSolicitud BETWEEN 2000 AND 2999;
DELETE FROM solicitudes_reingreso WHERE idSolicitud BETWEEN 2000 AND 2999;
DELETE FROM solicitudes_homogolacion WHERE idSolicitud BETWEEN 2000 AND 2999;
DELETE FROM solicitudes_ecaes WHERE idSolicitud BETWEEN 2000 AND 2999;
DELETE FROM solicitudes_cursos_verano_preinscripcion WHERE idSolicitud BETWEEN 2000 AND 2999;
DELETE FROM documentos WHERE idSolicitud BETWEEN 2000 AND 2999;
DELETE FROM notificaciones WHERE idSolicitud BETWEEN 2000 AND 2999;
DELETE FROM solicitudes WHERE idSolicitud BETWEEN 2000 AND 2999;
DELETE FROM estadoscursos WHERE idfkCurso BETWEEN 100 AND 199;
DELETE FROM cursosestudiantes WHERE idCurso BETWEEN 100 AND 199 OR idUsuario BETWEEN 300 AND 399;
DELETE FROM cursos_ofertados WHERE idCurso BETWEEN 100 AND 199;
DELETE FROM usuarios WHERE idUsuario BETWEEN 300 AND 399;
COMMIT;
