package com.fomag.prestadores.evaluation;

import java.util.Locale;

public final class EvaluationTableResolver {

    private EvaluationTableResolver() {
    }

    public static EvaluationTableNames resolve(String area, boolean admin) {
        String normalized = area == null ? "" : area.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "juridico" -> admin
                    ? new EvaluationTableNames(
                    "items_software_juridico",
                    "calificacion_software_juridico",
                    "traza_calificacion_software_juridico")
                    : new EvaluationTableNames("juridico_items", "juridico_calificaciones", null);
            case "tecnico" -> admin
                    ? new EvaluationTableNames(
                    "items_software_tecnico",
                    "calificacion_software_tecnico",
                    "traza_calificacion_software_tecnico")
                    : new EvaluationTableNames("tecnico_items", "tecnico_calificaciones", null);
            case "financiero" -> admin
                    ? new EvaluationTableNames(
                    "items_software_financiero",
                    "calificacion_software_financiero",
                    "traza_calificacion_software_financiero")
                    : new EvaluationTableNames("financiero_items", "financiero_calificaciones", null);
            default -> throw new IllegalArgumentException("Area no soportada: " + area);
        };
    }
}
