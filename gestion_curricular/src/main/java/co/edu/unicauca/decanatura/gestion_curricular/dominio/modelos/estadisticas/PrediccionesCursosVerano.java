package co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas;

import java.util.List;

/**
 * Predicción de la demanda de cursos de verano. Tiene dos formas:
 * <ul>
 * <li>{@link PrediccionesCalculadas}: la de la regresión sobre el historial por periodo, con recomendaciones y
 * alertas.</li>
 * <li>{@link PrediccionesDeRespaldo}: la que queda si el cálculo falla; sin estimación y con listas vacías.</li>
 * </ul>
 */
public sealed interface PrediccionesCursosVerano permits PrediccionesCalculadas, PrediccionesDeRespaldo {

    /** Null si no hay historial suficiente (menos de dos periodos) o si el cálculo falló. */
    Integer demandaEstimadaProximoPeriodo();

    List<DemandaProyectada> materiasConTendenciaCreciente();

    List<DemandaProyectada> materiasConTendenciaDecreciente();

    List<DemandaProyectada> materiasEstables();

    List<DemandaProyectada> programasConTendenciaCreciente();

    List<DemandaProyectada> programasConTendenciaDecreciente();

    /** ALTA, MEDIA o BAJA; null si no hay proyección. */
    String confiabilidad();
}
