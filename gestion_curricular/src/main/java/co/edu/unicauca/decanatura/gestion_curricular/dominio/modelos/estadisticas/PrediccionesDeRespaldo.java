package co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas;

import java.util.List;
import java.util.Map;

/**
 * Predicción que queda si el cálculo falla: sin estimación ni confiabilidad, las listas van vacías y no hay
 * programas estables, predicción por programa, recomendaciones, alertas ni fecha.
 *
 * @param demandaEstimadaProximoPeriodo siempre null
 * @param prediccionesTemporales        siempre vacío (se responde {@code {}})
 * @param confiabilidad                 siempre null
 */
public record PrediccionesDeRespaldo(Integer demandaEstimadaProximoPeriodo,
        List<DemandaProyectada> materiasConTendenciaCreciente, List<DemandaProyectada> materiasConTendenciaDecreciente,
        List<DemandaProyectada> materiasEstables, List<DemandaProyectada> programasConTendenciaCreciente,
        List<DemandaProyectada> programasConTendenciaDecreciente, Map<String, Integer> prediccionesTemporales,
        String confiabilidad) implements PrediccionesCursosVerano {
}
