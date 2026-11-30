package co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas;

/**
 * Solicitudes de cursos de verano de un periodo académico: un punto del historial con el que se proyecta la demanda.
 *
 * @param periodo     periodo académico (YYYY-P)
 * @param solicitudes solicitudes de ese periodo
 */
public record DemandaPorPeriodo(String periodo, int solicitudes) {
}
