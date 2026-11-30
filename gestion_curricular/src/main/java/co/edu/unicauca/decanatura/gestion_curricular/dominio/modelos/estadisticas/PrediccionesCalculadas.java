package co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas;

import java.util.Date;
import java.util.List;

/**
 * Predicción de demanda calculada con regresión lineal sobre las solicitudes de cada periodo académico.
 *
 * @param demandaEstimadaProximoPeriodo    solicitudes estimadas para el siguiente periodo; null con menos de dos
 *                                         periodos de historial
 * @param periodoBase                      último periodo del historial: la demanda actual es la de este periodo
 * @param historialPorPeriodo              solicitudes de cada periodo usado en la proyección, del más antiguo al
 *                                         periodo base
 * @param materiasConTendenciaCreciente    materias que crecen
 * @param materiasConTendenciaDecreciente  materias que bajan
 * @param materiasEstables                 materias estables
 * @param programasConTendenciaCreciente   programas que crecen
 * @param programasConTendenciaDecreciente programas que bajan
 * @param programasEstables                programas estables
 * @param todasLasPrediccionesPorPrograma  todos los programas, en el orden del análisis por programa
 * @param prediccionesTemporales           mes con más solicitudes (dato observado)
 * @param recomendaciones                  plan de grupos y, si hay proyección, por materia y por programa que crece
 * @param alertasCriticas                  por materia y por programa
 * @param confiabilidad                    ALTA, MEDIA o BAJA según los periodos y el ajuste (R²); null sin proyección
 * @param fechaPrediccion                  momento de la predicción
 * @param estadisticasRecomendaciones      conteo de recomendaciones y alertas
 */
public record PrediccionesCalculadas(Integer demandaEstimadaProximoPeriodo, String periodoBase,
        List<DemandaPorPeriodo> historialPorPeriodo,
        List<DemandaProyectada> materiasConTendenciaCreciente, List<DemandaProyectada> materiasConTendenciaDecreciente,
        List<DemandaProyectada> materiasEstables, List<DemandaProyectada> programasConTendenciaCreciente,
        List<DemandaProyectada> programasConTendenciaDecreciente, List<DemandaProyectada> programasEstables,
        List<DemandaProyectada> todasLasPrediccionesPorPrograma, PrediccionTemporal prediccionesTemporales,
        List<RecomendacionCursosVerano> recomendaciones, List<AlertaCursosVerano> alertasCriticas,
        String confiabilidad, Date fechaPrediccion, EstadisticasRecomendaciones estadisticasRecomendaciones)
        implements PrediccionesCursosVerano {

    /**
     * Mes con más solicitudes y cuántas tuvo. Es un dato observado: no lleva estimación.
     */
    public record PrediccionTemporal(String mesPico, int demandaActualMesPico) {
    }

    /**
     * Recomendaciones en total y de cada prioridad, y número de alertas críticas.
     */
    public record EstadisticasRecomendaciones(int totalRecomendaciones, long prioridadAlta, long prioridadMedia,
            long prioridadBaja, int alertasCriticas) {
    }
}
