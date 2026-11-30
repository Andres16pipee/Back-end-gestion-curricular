package co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.DatoDemandaCursoVerano;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.AlertaPorPrograma;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.DemandaCursoVerano;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.DemandaPorPeriodo;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.DemandaProyectada;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.PrediccionesCalculadas;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionPlanGrupos;
import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas.RecomendacionPorMateria;

/**
 * Predicción de demanda de cursos de verano periodo a periodo: sin historial no se proyecta, con historial la
 * regresión sigue la tendencia entre periodos, las proyecciones por programa suman la del total y el plan de grupos
 * se calcula siempre.
 */
@DisplayName("PrediccionDemandaCursosVerano: proyección periodo a periodo")
class PrediccionDemandaCursosVeranoTest {

    private final PrediccionDemandaCursosVerano prediccion = new PrediccionDemandaCursosVerano();

    @Test
    @DisplayName("Con un solo periodo no proyecta, pero arma el plan de grupos con la demanda observada")
    void unSoloPeriodo() {
        List<DatoDemandaCursoVerano> datos = new ArrayList<>();
        agregar(datos, "Calculo", "Sistemas", "2025-2", 25);
        agregar(datos, "Fisica", "Electronica", "2025-2", 4);

        PrediccionesCalculadas p = generar(datos, null);

        assertThat(p.demandaEstimadaProximoPeriodo()).isNull();
        assertThat(p.confiabilidad()).isNull();
        assertThat(p.periodoBase()).isEqualTo("2025-2");
        assertThat(p.historialPorPeriodo()).containsExactly(new DemandaPorPeriodo("2025-2", 29));
        assertThat(p.materiasConTendenciaCreciente()).isEmpty();
        assertThat(p.todasLasPrediccionesPorPrograma()).isEmpty();
        assertThat(p.alertasCriticas()).isEmpty();

        assertThat(p.recomendaciones()).singleElement().isInstanceOf(RecomendacionPlanGrupos.class);
        RecomendacionPlanGrupos plan = (RecomendacionPlanGrupos) p.recomendaciones().get(0);
        assertThat(plan.materias()).containsExactly(
                new RecomendacionPlanGrupos.GruposDeMateria("Calculo", 25, false, 2),
                new RecomendacionPlanGrupos.GruposDeMateria("Fisica", 4, false, 1));
        assertThat(plan.prioridad()).isEqualTo("ALTA");
    }

    @Test
    @DisplayName("Con tres periodos en línea recta proyecta el siguiente con confiabilidad ALTA")
    void tresPeriodosCrecientes() {
        List<DatoDemandaCursoVerano> datos = new ArrayList<>();
        agregar(datos, "Calculo", "Sistemas", "2023-2", 10);
        agregar(datos, "Calculo", "Sistemas", "2024-2", 20);
        agregar(datos, "Calculo", "Sistemas", "2025-2", 30);

        PrediccionesCalculadas p = generar(datos, null);

        assertThat(p.demandaEstimadaProximoPeriodo()).isEqualTo(40);
        assertThat(p.confiabilidad()).isEqualTo("ALTA");
        assertThat(p.materiasConTendenciaCreciente())
                .containsExactly(new DemandaProyectada("Calculo", 30, 40, "CRECIENTE", 10, 33));
        assertThat(p.recomendaciones()).hasAtLeastOneElementOfType(RecomendacionPorMateria.class);
        // 40 solicitudes estimadas en un programa que crece: alerta de demanda concentrada
        assertThat(p.alertasCriticas()).singleElement().isInstanceOf(AlertaPorPrograma.class);
    }

    @Test
    @DisplayName("Un aumento de un estudiante se marca CRECIENTE, pero no genera recomendación ni alerta")
    void aumentoPequeno() {
        List<DatoDemandaCursoVerano> datos = new ArrayList<>();
        agregar(datos, "Calculo", "Sistemas", "2023-2", 12);
        agregar(datos, "Calculo", "Sistemas", "2024-2", 13);
        agregar(datos, "Calculo", "Sistemas", "2025-2", 14);

        PrediccionesCalculadas p = generar(datos, null);

        assertThat(p.materiasConTendenciaCreciente())
                .containsExactly(new DemandaProyectada("Calculo", 14, 15, "CRECIENTE", 1, 7));
        assertThat(p.recomendaciones()).singleElement().isInstanceOf(RecomendacionPlanGrupos.class);
        assertThat(p.alertasCriticas()).isEmpty();
    }

    @Test
    @DisplayName("Con dos periodos la confiabilidad es BAJA y una caída se marca DECRECIENTE")
    void dosPeriodosDecrecientes() {
        List<DatoDemandaCursoVerano> datos = new ArrayList<>();
        agregar(datos, "Calculo", "Sistemas", "2024-2", 12);
        agregar(datos, "Calculo", "Sistemas", "2025-2", 8);

        PrediccionesCalculadas p = generar(datos, null);

        assertThat(p.demandaEstimadaProximoPeriodo()).isEqualTo(4);
        assertThat(p.confiabilidad()).isEqualTo("BAJA");
        assertThat(p.materiasConTendenciaDecreciente()).extracting(DemandaProyectada::nombre)
                .containsExactly("Calculo");
        assertThat(p.recomendaciones()).singleElement().isInstanceOf(RecomendacionPlanGrupos.class);
    }

    @Test
    @DisplayName("Las proyecciones por programa suman la del total")
    void programasSumanElTotal() {
        List<DatoDemandaCursoVerano> datos = new ArrayList<>();
        agregar(datos, "Calculo", "Sistemas", "2023-2", 6);
        agregar(datos, "Calculo", "Sistemas", "2024-2", 9);
        agregar(datos, "Calculo", "Sistemas", "2025-2", 15);
        agregar(datos, "Fisica", "Electronica", "2023-2", 10);
        agregar(datos, "Fisica", "Electronica", "2024-2", 8);
        agregar(datos, "Fisica", "Electronica", "2025-2", 7);

        PrediccionesCalculadas p = generar(datos, null);

        int suma = p.todasLasPrediccionesPorPrograma().stream().mapToInt(DemandaProyectada::demandaEstimada).sum();
        assertThat(suma).isEqualTo(p.demandaEstimadaProximoPeriodo());
    }

    @Test
    @DisplayName("El periodo elegido es la base: descarta los posteriores y cuenta 0 si no tuvo solicitudes")
    void periodoBaseElegido() {
        List<DatoDemandaCursoVerano> datos = new ArrayList<>();
        agregar(datos, "Calculo", "Sistemas", "2023-2", 10);
        agregar(datos, "Calculo", "Sistemas", "2024-2", 10);
        agregar(datos, "Calculo", "Sistemas", "2026-2", 50);

        PrediccionesCalculadas p = generar(datos, "2025-2");

        assertThat(p.periodoBase()).isEqualTo("2025-2");
        assertThat(p.historialPorPeriodo()).containsExactly(new DemandaPorPeriodo("2023-2", 10),
                new DemandaPorPeriodo("2024-2", 10), new DemandaPorPeriodo("2025-2", 0));
    }

    @Test
    @DisplayName("Sin solicitudes no hay estimación, plan de grupos ni mes pico")
    void sinSolicitudes() {
        PrediccionesCalculadas p = (PrediccionesCalculadas) prediccion.generar(List.of(), null, Map.of("Julio", 0),
                List.of(), List.of());

        assertThat(p.demandaEstimadaProximoPeriodo()).isNull();
        assertThat(p.periodoBase()).isNull();
        assertThat(p.recomendaciones()).isEmpty();
        assertThat(p.prediccionesTemporales()).isNull();
    }

    private static void agregar(List<DatoDemandaCursoVerano> datos, String materia, String programa, String periodo,
            int cantidad) {
        for (int i = 0; i < cantidad; i++) {
            datos.add(new DatoDemandaCursoVerano(materia, programa, periodo));
        }
    }

    /** Como lo arma EstadisticasCursosVerano: materias y programas de mayor a menor, y el mes pico en julio. */
    private PrediccionesCalculadas generar(List<DatoDemandaCursoVerano> datos, String periodoBase) {
        Map<String, Integer> porMateria = new LinkedHashMap<>();
        Map<String, Integer> porPrograma = new LinkedHashMap<>();
        for (DatoDemandaCursoVerano dato : datos) {
            porMateria.merge(dato.materia(), 1, Integer::sum);
            porPrograma.merge(dato.programa(), 1, Integer::sum);
        }
        return (PrediccionesCalculadas) prediccion.generar(datos, periodoBase, Map.of("Julio", datos.size()),
                conteos(porMateria), conteos(porPrograma));
    }

    private static List<DemandaCursoVerano> conteos(Map<String, Integer> porNombre) {
        List<DemandaCursoVerano> lista = new ArrayList<>();
        porNombre.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(e -> lista.add(new DemandaCursoVerano(e.getKey(), e.getValue(), 0.0)));
        return lista;
    }
}
