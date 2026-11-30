package co.edu.unicauca.decanatura.gestion_curricular.dominio.servicios;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Predicate;

import org.apache.commons.math3.stat.regression.SimpleRegression;

import co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.DatoDemandaCursoVerano;

/**
 * Modelo de la proyección de demanda de cursos de verano: regresión lineal simple sobre las solicitudes de cada
 * periodo académico (x = posición del periodo en el historial, y = solicitudes de ese periodo).
 * <p>
 * Los cursos de verano se ofertan una vez por periodo, así que la tendencia se mide de un periodo a otro y no entre
 * meses de un mismo periodo. Con menos de dos periodos no hay recta que ajustar y no se proyecta: no se inventa una
 * tendencia. Como la regresión es lineal en y, la suma de las proyecciones de cada programa coincide con la del
 * total (salvo redondeo y las que el piso en 0 corta).
 */
final class ProyeccionDemandaCursosVerano {

    /** Variación porcentual (redondeada) a partir de la cual una tendencia deja de ser ESTABLE. */
    private static final int UMBRAL_TENDENCIA = 5;

    /** R² desde el que el ajuste se considera bueno (ALTA) o aceptable (MEDIA), con tres periodos o más. */
    private static final double R2_ALTA = 0.7;
    private static final double R2_MEDIA = 0.4;

    private ProyeccionDemandaCursosVerano() {
    }

    /**
     * Demanda del periodo base y la estimada para el siguiente.
     *
     * @param rCuadrado ajuste de la recta; NaN con dos periodos (la recta pasa por ambos) o si la serie es constante
     */
    record Estimacion(int demandaActual, int demandaEstimada, String tendencia, double rCuadrado) {
    }

    /**
     * Periodos del historial, ordenados del más antiguo al periodo base. Si se pide un periodo base, se descartan
     * los posteriores y el base se incluye aunque no tenga solicitudes (su demanda es 0). Sin periodo base, el base
     * es el último con solicitudes.
     */
    static List<String> periodos(List<DatoDemandaCursoVerano> datos, String periodoBase) {
        TreeSet<String> periodos = new TreeSet<>();
        datos.stream().map(DatoDemandaCursoVerano::periodo).filter(Objects::nonNull)
                .filter(p -> periodoBase == null || p.compareTo(periodoBase) <= 0)
                .forEach(periodos::add);
        if (periodoBase != null) {
            periodos.add(periodoBase);
        }
        return List.copyOf(periodos);
    }

    /** Solicitudes de cada periodo que cumplen el filtro, en el orden de {@code periodos}. */
    static int[] serie(List<DatoDemandaCursoVerano> datos, List<String> periodos,
            Predicate<DatoDemandaCursoVerano> filtro) {
        int[] serie = new int[periodos.size()];
        for (DatoDemandaCursoVerano dato : datos) {
            int i = dato.periodo() != null ? periodos.indexOf(dato.periodo()) : -1;
            if (i >= 0 && filtro.test(dato)) {
                serie[i]++;
            }
        }
        return serie;
    }

    /**
     * Proyecta el periodo siguiente al último de la serie. Null con menos de dos periodos. La estimación no baja de
     * 0. La tendencia sale de comparar la estimación con la demanda del periodo base, así que siempre concuerda con
     * el porcentaje de variación que se muestra.
     */
    static Estimacion estimar(int[] serie) {
        int n = serie.length;
        if (n < 2) {
            return null;
        }
        SimpleRegression regresion = new SimpleRegression();
        for (int i = 0; i < n; i++) {
            regresion.addData(i + 1, serie[i]);
        }
        int actual = serie[n - 1];
        int estimada = (int) Math.round(Math.max(0, regresion.predict(n + 1)));
        int porcentaje = porcentajeVariacion(actual, estimada);
        String tendencia;
        if (actual == 0) {
            tendencia = estimada > 0 ? "CRECIENTE" : "ESTABLE";
        } else {
            tendencia = porcentaje >= UMBRAL_TENDENCIA ? "CRECIENTE"
                    : porcentaje <= -UMBRAL_TENDENCIA ? "DECRECIENTE" : "ESTABLE";
        }
        return new Estimacion(actual, estimada, tendencia, n > 2 ? regresion.getRSquare() : Double.NaN);
    }

    /**
     * Confianza en la proyección: con dos periodos es BAJA (cualquier par de puntos define una recta); con tres o
     * más depende del R² (una serie constante se predice sin error: ALTA). Null si no hay proyección.
     */
    static String confiabilidad(Estimacion estimacion, int periodos) {
        if (estimacion == null) {
            return null;
        }
        if (periodos < 3) {
            return "BAJA";
        }
        double r2 = estimacion.rCuadrado();
        if (Double.isNaN(r2) || r2 >= R2_ALTA) {
            return "ALTA";
        }
        return r2 >= R2_MEDIA ? "MEDIA" : "BAJA";
    }

    static int porcentajeVariacion(int demandaActual, int demandaEstimada) {
        return demandaActual > 0
                ? (int) Math.round(((double) (demandaEstimada - demandaActual) / demandaActual) * 100.0)
                : 0;
    }

    /** Mes con más solicitudes, o null si ningún mes tiene. */
    static String encontrarMesPico(Map<String, Integer> demandaPorMes) {
        return demandaPorMes.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }
}
