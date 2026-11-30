package co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios;

import static co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios.ProyeccionDemandaCursosVerano.confiabilidad;
import static co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios.ProyeccionDemandaCursosVerano.encontrarMesPico;
import static co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios.ProyeccionDemandaCursosVerano.estimar;
import static co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios.ProyeccionDemandaCursosVerano.periodos;
import static co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios.ProyeccionDemandaCursosVerano.porcentajeVariacion;
import static co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios.ProyeccionDemandaCursosVerano.serie;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import lombok.extern.slf4j.Slf4j;

import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.DatoDemandaCursoVerano;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.AlertaCursosVerano;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.DemandaCursoVerano;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.DemandaPorPeriodo;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.DemandaProyectada;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.PrediccionesCalculadas;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.PrediccionesCursosVerano;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.PrediccionesDeRespaldo;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionCursosVerano;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionPlanGrupos.GruposDeMateria;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios.ProyeccionDemandaCursosVerano.Estimacion;

/**
 * Predicción de la demanda de cursos de verano (regresión lineal simple sobre las solicitudes de cada periodo) y las
 * recomendaciones y alertas que se derivan de ella. Es lógica de negocio pura: no conoce la base de datos; recibe los
 * datos ya extraídos de cada solicitud. El modelo está en {@link ProyeccionDemandaCursosVerano}, las recomendaciones
 * en {@link RecomendacionesDemandaCursosVerano} y las alertas en {@link AlertasDemandaCursosVerano}.
 */
@Slf4j
public class PrediccionDemandaCursosVerano {

    /**
     * Genera la predicción. Si el cálculo falla, devuelve la de respaldo.
     *
     * @param historial           solicitudes de todos los periodos (ya filtradas por programa, no por periodo)
     * @param periodoBase         periodo que se toma como actual; null para el último con solicitudes
     * @param demandaPorMes       solicitudes de cada mes de lo que se está viendo, para el mes pico
     * @param topMaterias         materias a proyectar, en el orden en que se muestran
     * @param analisisPorPrograma programas a proyectar, en el orden en que se muestran
     */
    public PrediccionesCursosVerano generar(List<DatoDemandaCursoVerano> historial, String periodoBase,
            Map<String, Integer> demandaPorMes, List<DemandaCursoVerano> topMaterias,
            List<DemandaCursoVerano> analisisPorPrograma) {
        try {
            List<String> periodos = periodos(historial, periodoBase);
            String base = periodos.isEmpty() ? null : periodos.get(periodos.size() - 1);
            int[] total = serie(historial, periodos, s -> true);

            List<DemandaPorPeriodo> historialPorPeriodo = new ArrayList<>();
            for (int i = 0; i < periodos.size(); i++) {
                historialPorPeriodo.add(new DemandaPorPeriodo(periodos.get(i), total[i]));
            }
            Estimacion estimacionTotal = estimar(total);

            // Materias: proyección (si hay historial) y grupos necesarios
            List<DemandaProyectada> materiasCrecientes = new ArrayList<>();
            List<DemandaProyectada> materiasDecrecientes = new ArrayList<>();
            List<DemandaProyectada> materiasEstables = new ArrayList<>();
            List<GruposDeMateria> gruposPorMateria = new ArrayList<>();
            for (DemandaCursoVerano materia : topMaterias) {
                int[] serieMateria = serie(historial, periodos, mismoNombre(materia.nombre(), true));
                Estimacion estimacion = estimar(serieMateria);
                if (estimacion != null) {
                    clasificar(proyeccion(materia.nombre(), estimacion), materiasCrecientes, materiasDecrecientes,
                            materiasEstables);
                }
                int demanda = estimacion != null ? estimacion.demandaEstimada()
                        : serieMateria.length > 0 ? serieMateria[serieMateria.length - 1] : 0;
                if (demanda > 0) {
                    gruposPorMateria.add(new GruposDeMateria(materia.nombre(), demanda, estimacion != null,
                            RecomendacionesDemandaCursosVerano.grupos(demanda)));
                }
            }

            // Programas
            List<DemandaProyectada> programasCrecientes = new ArrayList<>();
            List<DemandaProyectada> programasDecrecientes = new ArrayList<>();
            List<DemandaProyectada> programasEstables = new ArrayList<>();
            List<DemandaProyectada> todasPorPrograma = new ArrayList<>();
            for (DemandaCursoVerano programa : analisisPorPrograma) {
                Estimacion estimacion = estimar(serie(historial, periodos, mismoNombre(programa.nombre(), false)));
                if (estimacion != null) {
                    DemandaProyectada proyeccion = proyeccion(programa.nombre(), estimacion);
                    clasificar(proyeccion, programasCrecientes, programasDecrecientes, programasEstables);
                    todasPorPrograma.add(proyeccion);
                }
            }

            String mesPico = encontrarMesPico(demandaPorMes);
            PrediccionesCalculadas.PrediccionTemporal mesDeMayorDemanda = mesPico != null
                    ? new PrediccionesCalculadas.PrediccionTemporal(mesPico, demandaPorMes.get(mesPico))
                    : null;

            List<RecomendacionCursosVerano> recomendaciones = RecomendacionesDemandaCursosVerano.generar(
                    materiasCrecientes, programasCrecientes, base, gruposPorMateria);
            List<AlertaCursosVerano> alertas = AlertasDemandaCursosVerano.generar(materiasCrecientes,
                    programasCrecientes);

            PrediccionesCalculadas.EstadisticasRecomendaciones conteo =
                    new PrediccionesCalculadas.EstadisticasRecomendaciones(recomendaciones.size(),
                            contar(recomendaciones, "ALTA"), contar(recomendaciones, "MEDIA"),
                            contar(recomendaciones, "BAJA"), alertas.size());

            return new PrediccionesCalculadas(
                    estimacionTotal != null ? estimacionTotal.demandaEstimada() : null, base, historialPorPeriodo,
                    materiasCrecientes, materiasDecrecientes, materiasEstables,
                    programasCrecientes, programasDecrecientes, programasEstables, todasPorPrograma,
                    mesDeMayorDemanda, recomendaciones, alertas,
                    confiabilidad(estimacionTotal, periodos.size()), new Date(), conteo);

        } catch (RuntimeException e) {
            log.error("Error generando la prediccion de demanda de cursos de verano", e);
            return new PrediccionesDeRespaldo(null, new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                    new ArrayList<>(), new ArrayList<>(), new HashMap<>(), null);
        }
    }

    /** Solicitudes de la materia (o del programa) con ese nombre, sin distinguir mayúsculas. */
    private static Predicate<DatoDemandaCursoVerano> mismoNombre(String nombre, boolean materia) {
        return s -> {
            String valor = materia ? s.materia() : s.programa();
            return valor != null && valor.equalsIgnoreCase(nombre);
        };
    }

    private static void clasificar(DemandaProyectada proyeccion, List<DemandaProyectada> crecientes,
            List<DemandaProyectada> decrecientes, List<DemandaProyectada> estables) {
        switch (proyeccion.tendencia()) {
            case "CRECIENTE" -> crecientes.add(proyeccion);
            case "DECRECIENTE" -> decrecientes.add(proyeccion);
            default -> estables.add(proyeccion);
        }
    }

    private static long contar(List<RecomendacionCursosVerano> recomendaciones, String prioridad) {
        return recomendaciones.stream().filter(r -> prioridad.equals(r.prioridad())).count();
    }

    /** Proyección de una materia o un programa (sin campos técnicos como la pendiente o el R²). */
    private static DemandaProyectada proyeccion(String nombre, Estimacion estimacion) {
        int actual = estimacion.demandaActual();
        int estimada = estimacion.demandaEstimada();
        return new DemandaProyectada(nombre, actual, estimada, estimacion.tendencia(), estimada - actual,
                porcentajeVariacion(actual, estimada));
    }
}
