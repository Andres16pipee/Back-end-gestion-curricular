package co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas;

import java.util.List;

/**
 * Recomendación que se deriva de la demanda de cursos de verano: ampliar la oferta de una materia que crece
 * ({@link RecomendacionPorMateria}), priorizar un programa que crece ({@link RecomendacionPorPrograma}) o el plan de
 * grupos de cada materia ({@link RecomendacionPlanGrupos}).
 */
public sealed interface RecomendacionCursosVerano
        permits RecomendacionPorMateria, RecomendacionPorPrograma, RecomendacionPlanGrupos {

    String id();

    String tipo();

    String categoria();

    /** ALTA, MEDIA o BAJA. */
    String prioridad();

    String titulo();

    String descripcion();

    List<String> acciones();

    String justificacion();
}
