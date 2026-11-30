package co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios;

import java.util.ArrayList;
import java.util.List;

import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.DemandaProyectada;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionCursosVerano;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionPlanGrupos;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionPlanGrupos.GruposDeMateria;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionPorMateria;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionPorPrograma;

/**
 * Recomendaciones accionables que se derivan de la demanda de cursos de verano: ampliar la oferta de cada materia
 * que crece, priorizar cada programa que crece y el plan de grupos de cada materia.
 */
final class RecomendacionesDemandaCursosVerano {

    /** Estudiantes por grupo de un curso de verano. */
    static final int CAPACIDAD_GRUPO = 20;

    private RecomendacionesDemandaCursosVerano() {
    }

    /** Primero las de materia, luego las de programa y por último el plan de grupos, si hay materias con demanda. */
    static List<RecomendacionCursosVerano> generar(List<DemandaProyectada> materiasConTendenciaCreciente,
            List<DemandaProyectada> programasConTendenciaCreciente, String periodoBase,
            List<GruposDeMateria> gruposPorMateria) {
        List<RecomendacionCursosVerano> recomendaciones = new ArrayList<>();
        for (DemandaProyectada materia : materiasConTendenciaCreciente) {
            recomendaciones.add(porMateria(materia));
        }
        for (DemandaProyectada programa : programasConTendenciaCreciente) {
            recomendaciones.add(porPrograma(programa));
        }
        if (!gruposPorMateria.isEmpty()) {
            recomendaciones.add(planGrupos(periodoBase, gruposPorMateria));
        }
        return recomendaciones;
    }

    /** Grupos necesarios para una demanda: al menos uno si hay demanda. */
    static int grupos(int demanda) {
        return (int) Math.ceil(demanda / (double) CAPACIDAD_GRUPO);
    }

    private static RecomendacionPlanGrupos planGrupos(String periodoBase, List<GruposDeMateria> materias) {
        int totalGrupos = materias.stream().mapToInt(GruposDeMateria::grupos).sum();
        boolean conEstimacion = materias.stream().anyMatch(GruposDeMateria::estimada);
        List<String> acciones = new ArrayList<>();
        for (GruposDeMateria m : materias) {
            boolean una = m.demanda() == 1;
            acciones.add(String.format("%s: %d %s %s -> %d %s", m.materia(), m.demanda(),
                    una ? "solicitud" : "solicitudes",
                    m.estimada() ? (una ? "estimada" : "estimadas") : "en " + periodoBase,
                    m.grupos(), m.grupos() == 1 ? "grupo" : "grupos"));
        }
        String descripcion = String.format(
                "Para atender la demanda %s %s %d %s de hasta %d estudiantes en %d %s.",
                conEstimacion ? "estimada del siguiente periodo" : "observada en " + periodoBase,
                totalGrupos == 1 ? "se necesita" : "se necesitan", totalGrupos,
                totalGrupos == 1 ? "grupo" : "grupos", CAPACIDAD_GRUPO, materias.size(),
                materias.size() == 1 ? "materia" : "materias");
        String justificacion = conEstimacion
                ? "Los grupos se calculan con la demanda proyectada de cada materia."
                : "Aun no hay historial de varios periodos para proyectar, asi que se toma la demanda del ultimo periodo.";
        return new RecomendacionPlanGrupos("PLAN_GRUPOS", "PLAN_GRUPOS", "CAPACIDAD",
                totalGrupos > materias.size() ? "ALTA" : "MEDIA", "Plan de grupos para el proximo verano",
                periodoBase, CAPACIDAD_GRUPO, materias, descripcion, acciones, justificacion);
    }

    private static RecomendacionPorMateria porMateria(DemandaProyectada materia) {
        String nombreMateria = materia.nombre();
        int demandaActualMateria = materia.demandaActual();
        int demandaEstimadaMateria = materia.demandaEstimada();
        int variacion = materia.variacion();
        int porcentajeVariacion = materia.porcentajeVariacion();

        // Calcular recursos necesarios
        int gruposActuales = Math.max(1, grupos(demandaActualMateria));
        int gruposRecomendados = Math.max(1, grupos(demandaEstimadaMateria));
        int docentesNecesarios = gruposRecomendados;
        int aulasNecesarias = gruposRecomendados;

        // Determinar prioridad y urgencia
        String prioridad = porcentajeVariacion > 30 ? "ALTA" :
                          porcentajeVariacion > 15 ? "MEDIA" : "BAJA";
        String id = "MAT_" + nombreMateria.replaceAll("\\s+", "_").toUpperCase();

        // Recursos necesarios
        RecomendacionPorMateria.Recursos recursos = new RecomendacionPorMateria.Recursos(
                docentesNecesarios, aulasNecesarias,
                nombreMateria.toLowerCase().contains("programacion") ||
                        nombreMateria.toLowerCase().contains("base") ? docentesNecesarios : 0,
                gruposActuales, gruposRecomendados, CAPACIDAD_GRUPO);

        // Descripcion detallada
        String descripcion = String.format(
            "La materia %s presenta una tendencia de crecimiento del %d%%, pasando de %d a %d estudiantes proyectados. " +
            "Se recomienda ampliar la oferta para garantizar cobertura completa.",
            nombreMateria, porcentajeVariacion, demandaActualMateria, demandaEstimadaMateria);

        // Acciones especificas
        List<String> acciones = new ArrayList<>();
        if (gruposRecomendados > gruposActuales) {
            int gruposAdicionales = gruposRecomendados - gruposActuales;
            acciones.add(String.format("Abrir %d %s %s de " + CAPACIDAD_GRUPO + " estudiantes",
                                      gruposAdicionales,
                                      gruposAdicionales == 1 ? "grupo" : "grupos",
                                      gruposAdicionales == 1 ? "adicional" : "adicionales"));
        }
        acciones.add(String.format("Contratar %d %s %s",
                                  docentesNecesarios,
                                  docentesNecesarios == 1 ? "docente" : "docentes",
                                  docentesNecesarios == 1 ? "especializado" : "especializados"));
        acciones.add(String.format("Reservar %d %s",
                                  aulasNecesarias,
                                  aulasNecesarias == 1 ? "aula o laboratorio" : "aulas o laboratorios"));
        if (porcentajeVariacion > 30) {
            acciones.add("URGENTE: Iniciar gestion con 2 meses de anticipacion");
        }
        acciones.add("Publicar oferta academica con suficiente antelacion");

        // Justificacion simplificada
        String justificacion = String.format(
            "Con base en las tendencias observadas en periodos anteriores, " +
            "se estima un incremento de %d %s (%d%% de crecimiento).",
            variacion,
            variacion == 1 ? "estudiante" : "estudiantes",
            porcentajeVariacion);

        // Impacto esperado
        RecomendacionPorMateria.Impacto impacto =
                new RecomendacionPorMateria.Impacto(demandaEstimadaMateria, variacion, "100%");

        return new RecomendacionPorMateria(id, "OFERTA_MATERIA", "CURSOS_VERANO", prioridad,
                "Ampliar oferta de " + nombreMateria, nombreMateria,
                demandaActualMateria, demandaEstimadaMateria, variacion, porcentajeVariacion,
                recursos, descripcion, acciones, justificacion, impacto);
    }

    private static RecomendacionPorPrograma porPrograma(DemandaProyectada programa) {
        String nombrePrograma = programa.nombre();
        int demandaActualPrograma = programa.demandaActual();
        int demandaEstimadaPrograma = programa.demandaEstimada();
        int variacion = programa.variacion();
        int porcentajeVariacion = programa.porcentajeVariacion();

        String prioridad = porcentajeVariacion > 25 ? "ALTA" :
                          porcentajeVariacion > 10 ? "MEDIA" : "BAJA";
        String id = "PROG_" + nombrePrograma.replaceAll("\\s+", "_").toUpperCase();

        // Descripcion estrategica
        String descripcion = String.format(
            "%s muestra un crecimiento significativo del %d%% en la demanda de cursos de verano. " +
            "Se proyectan %d solicitudes para el proximo periodo, con un incremento de %d %s. " +
            "Es prioritario garantizar oferta academica suficiente para este programa.",
            nombrePrograma, porcentajeVariacion, demandaEstimadaPrograma, variacion,
            variacion == 1 ? "estudiante" : "estudiantes");

        // Acciones estrategicas
        List<String> acciones = new ArrayList<>();
        acciones.add(String.format("Ampliar oferta de cursos de verano en %d %s",
                                  variacion,
                                  variacion == 1 ? "cupo" : "cupos"));
        acciones.add("Identificar materias criticas del programa con mayor demanda");
        acciones.add("Coordinar con director(a) de programa para validar necesidades");
        acciones.add("Evaluar disponibilidad de docentes del programa");
        if (porcentajeVariacion > 25) {
            acciones.add("CRITICO: Programa de alta demanda requiere atencion inmediata");
        }

        // Justificacion simplificada
        String justificacion = String.format(
            "El analisis de tendencias historicas indica un crecimiento sostenido de %d %s. " +
            "Representa una oportunidad para mejorar los indicadores academicos del programa.",
            variacion,
            variacion == 1 ? "solicitud" : "solicitudes");

        // Beneficios esperados
        List<String> beneficios = new ArrayList<>();
        beneficios.add("Reduccion de desercion por perdida de materias");
        beneficios.add("Mejora en tiempos de graduacion");
        beneficios.add("Mayor satisfaccion estudiantil");
        beneficios.add("Optimizacion de trayectorias academicas");

        return new RecomendacionPorPrograma(id, "ENFOQUE_PROGRAMA", "ESTRATEGIA_ACADEMICA", prioridad,
                "Priorizar oferta para " + nombrePrograma, nombrePrograma,
                demandaActualPrograma, demandaEstimadaPrograma, variacion, porcentajeVariacion,
                descripcion, acciones, justificacion, beneficios);
    }
}
