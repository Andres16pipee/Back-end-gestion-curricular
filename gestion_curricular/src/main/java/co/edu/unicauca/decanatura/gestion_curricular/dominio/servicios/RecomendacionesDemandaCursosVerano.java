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

    /**
     * Estudiantes más que debe sumar una materia o un programa para recomendar algo. Con números pequeños el
     * porcentaje engaña: pasar de 3 a 4 es +33 % y es un solo estudiante.
     */
    static final int INCREMENTO_MINIMO = 2;

    /** Estudiantes más desde los que un crecimiento puede ser de prioridad ALTA (y llevar acciones urgentes). */
    static final int INCREMENTO_ALTO = 5;

    private RecomendacionesDemandaCursosVerano() {
    }

    /**
     * Primero las de materia, luego las de programa (las que suben al menos {@link #INCREMENTO_MINIMO}) y por último
     * el plan de grupos, si hay materias con demanda.
     */
    static List<RecomendacionCursosVerano> generar(List<DemandaProyectada> materiasConTendenciaCreciente,
            List<DemandaProyectada> programasConTendenciaCreciente, String periodoBase,
            List<GruposDeMateria> gruposPorMateria) {
        List<RecomendacionCursosVerano> recomendaciones = new ArrayList<>();
        for (DemandaProyectada materia : materiasConTendenciaCreciente) {
            if (materia.variacion() >= INCREMENTO_MINIMO) {
                recomendaciones.add(porMateria(materia));
            }
        }
        for (DemandaProyectada programa : programasConTendenciaCreciente) {
            if (programa.variacion() >= INCREMENTO_MINIMO) {
                recomendaciones.add(porPrograma(programa));
            }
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

    /** ALTA exige un porcentaje alto y un aumento de al menos {@link #INCREMENTO_ALTO} estudiantes. */
    private static String prioridad(int porcentaje, int variacion, int umbralAlto, int umbralMedio) {
        if (porcentaje > umbralAlto && variacion >= INCREMENTO_ALTO) {
            return "ALTA";
        }
        return porcentaje > umbralMedio ? "MEDIA" : "BAJA";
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
        String prioridad = prioridad(porcentajeVariacion, variacion, 30, 15);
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
        acciones.add(String.format("Asignar %d %s",
                                  docentesNecesarios,
                                  docentesNecesarios == 1 ? "docente" : "docentes"));
        acciones.add(String.format("Reservar %d %s",
                                  aulasNecesarias,
                                  aulasNecesarias == 1 ? "aula o laboratorio" : "aulas o laboratorios"));
        if ("ALTA".equals(prioridad)) {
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

        String prioridad = prioridad(porcentajeVariacion, variacion, 25, 10);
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
        if ("ALTA".equals(prioridad)) {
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
