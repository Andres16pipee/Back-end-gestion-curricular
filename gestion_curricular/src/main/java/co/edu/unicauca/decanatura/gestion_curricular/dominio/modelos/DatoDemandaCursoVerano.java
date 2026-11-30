package co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos;

/**
 * Lo que la predicción de demanda necesita de una solicitud de curso de verano.
 *
 * @param materia  nombre de la materia del curso solicitado, o null
 * @param programa nombre del programa del estudiante, o null
 * @param periodo  periodo académico de la solicitud (YYYY-P), o null si no se puede saber
 */
public record DatoDemandaCursoVerano(String materia, String programa, String periodo) {
}
