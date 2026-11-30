package co.edu.unicauca.decanatura.gestion_curricular.dominio.modelos.estadisticas;

import java.util.List;

/**
 * Cuántos grupos abrir de cada materia para atender su demanda (tipo PLAN_GRUPOS). No necesita historial: usa la
 * demanda estimada si la hay y, si no, la del periodo base.
 *
 * @param periodoBase       periodo cuya demanda se toma como referencia
 * @param capacidadPorGrupo estudiantes por grupo
 * @param materias          grupos de cada materia, de mayor a menor demanda
 */
public record RecomendacionPlanGrupos(String id, String tipo, String categoria, String prioridad, String titulo,
        String periodoBase, int capacidadPorGrupo, List<GruposDeMateria> materias, String descripcion,
        List<String> acciones, String justificacion) implements RecomendacionCursosVerano {

    /**
     * @param demanda  solicitudes con las que se calculan los grupos
     * @param estimada true si la demanda es la estimada para el siguiente periodo, false si es la observada
     * @param grupos   grupos necesarios: la demanda entre la capacidad, redondeada hacia arriba
     */
    public record GruposDeMateria(String materia, int demanda, boolean estimada, int grupos) {
    }
}
