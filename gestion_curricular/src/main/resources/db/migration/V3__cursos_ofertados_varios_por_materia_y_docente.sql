-- Una materia se puede ofertar en cada verano (y en varios grupos), y un docente puede dictar varios cursos.
-- V1 dejó idfkMateria e idfkDocente con índice único (venían de un @OneToOne): una materia solo se podía
-- ofertar una vez en toda la historia. No borra datos.
--
-- Las llaves foráneas necesitan un índice: primero se crean índices normales y luego se quitan los únicos.
ALTER TABLE Cursos_ofertados
    ADD INDEX idx_cursos_ofertados_materia (idfkMateria),
    ADD INDEX idx_cursos_ofertados_docente (idfkDocente);

ALTER TABLE Cursos_ofertados
    DROP INDEX UK_jtswq606tkpa13mdgv3qsxqyi,
    DROP INDEX UK_3ochhytns8xfjaus54hapq3tx;
