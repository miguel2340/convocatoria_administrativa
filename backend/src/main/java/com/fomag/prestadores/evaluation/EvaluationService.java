package com.fomag.prestadores.evaluation;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EvaluationService {

    private static final LocalDate BASE_DATE = LocalDate.of(2025, 6, 6);
    private final JdbcTemplate jdbcTemplate;

    public List<EvaluationSummary> findSummary(String searchNit, String estado, boolean admin) {
        String search = normalize(searchNit);
        EvaluationTableNames juridico = EvaluationTableResolver.resolve("juridico", admin);
        EvaluationTableNames tecnico = EvaluationTableResolver.resolve("tecnico", admin);
        EvaluationTableNames financiero = EvaluationTableResolver.resolve("financiero", admin);

        StringBuilder sql = new StringBuilder("""
            WITH totals AS (
                SELECT
                    (SELECT COUNT(*) FROM %s) AS total_juridico,
                    (SELECT COUNT(*) FROM %s) AS total_tecnico,
                    (SELECT COUNT(*) FROM %s) AS total_financiero
            ),
            nits_inscritos AS (
                SELECT DISTINCT REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit_normalizado
                FROM registro_prestadores
                WHERE fecha_registro >= ?
            ),
            cal_juridico AS (
                SELECT REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit_normalizado, COUNT(*) AS cant_juridico
                FROM %s
                GROUP BY REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '')
            ),
            cal_tecnico AS (
                SELECT REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit_normalizado, COUNT(*) AS cant_tecnico
                FROM %s
                GROUP BY REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '')
            ),
            cal_financiero AS (
                SELECT REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit_normalizado, COUNT(*) AS cant_financiero
                FROM %s
                GROUP BY REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '')
            )
            SELECT * FROM (
                SELECT
                    n.nit_normalizado AS nit,
                    ISNULL(j.cant_juridico, 0) AS juridico,
                    ISNULL(t.cant_tecnico, 0) AS tecnico,
                    ISNULL(f.cant_financiero, 0) AS financiero,
                    CASE
                        WHEN totals.total_juridico > 0
                         AND totals.total_tecnico > 0
                         AND totals.total_financiero > 0
                         AND ISNULL(j.cant_juridico, 0) = totals.total_juridico
                         AND ISNULL(t.cant_tecnico, 0) = totals.total_tecnico
                         AND ISNULL(f.cant_financiero, 0) = totals.total_financiero
                            THEN 'CALIFICADO'
                        WHEN ISNULL(j.cant_juridico, 0) = 0
                         AND ISNULL(t.cant_tecnico, 0) = 0
                         AND ISNULL(f.cant_financiero, 0) = 0
                            THEN 'NO CALIFICADO'
                        ELSE 'PARCIALMENTE CALIFICADO'
                    END AS estado_calificacion
                FROM nits_inscritos n
                CROSS JOIN totals
                LEFT JOIN cal_juridico j ON n.nit_normalizado = j.nit_normalizado
                LEFT JOIN cal_tecnico t ON n.nit_normalizado = t.nit_normalizado
                LEFT JOIN cal_financiero f ON n.nit_normalizado = f.nit_normalizado
            ) Q WHERE 1=1
        """.formatted(
                juridico.itemTable(),
                tecnico.itemTable(),
                financiero.itemTable(),
                juridico.calificacionTable(),
                tecnico.calificacionTable(),
                financiero.calificacionTable()
        ));

        List<Object> params = new ArrayList<>();
        params.add(BASE_DATE);

        if (search != null && !search.isEmpty()) {
            sql.append(" AND Q.nit LIKE ?");
            params.add("%" + search + "%");
        }
        if (estado != null && !estado.isBlank()) {
            sql.append(" AND Q.estado_calificacion = ?");
            params.add(estado);
        }

        sql.append(" ORDER BY Q.estado_calificacion, Q.nit");

        return jdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> EvaluationSummary.builder()
                .nit(rs.getString("nit"))
                .juridico(rs.getInt("juridico"))
                .tecnico(rs.getInt("tecnico"))
                .financiero(rs.getInt("financiero"))
                .estado(rs.getString("estado_calificacion"))
                .build());
    }

    public List<EvaluationDetail> findDetail(String nit, boolean admin) {
        String normalized = normalize(nit);
        if (normalized == null || normalized.isEmpty()) {
            return List.of();
        }

        EvaluationTableNames juridico = EvaluationTableResolver.resolve("juridico", admin);
        EvaluationTableNames tecnico = EvaluationTableResolver.resolve("tecnico", admin);
        EvaluationTableNames financiero = EvaluationTableResolver.resolve("financiero", admin);

        String sql = admin
                ? """
                    SELECT
                        it.tipo_calificacion,
                        it.numero,
                        it.documento_revisar,
                        it.descripcion,
                        cal.resultado,
                        cal.observacion,
                        cal.fecha_evaluacion
                    FROM (
                        SELECT TOP (1000) 'JURIDICO' AS tipo_calificacion, id, numero, documento_revisar, descripcion FROM %s
                        UNION ALL
                        SELECT 'TECNICO', id, numero, documento_revisar, descripcion FROM %s
                        UNION ALL
                        SELECT 'FINANCIERO', id, numero, documento_revisar, descripcion FROM %s
                    ) it
                    LEFT JOIN (
                        SELECT
                            REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit,
                            'JURIDICO' AS tipo_calificacion,
                            id_item,
                            calificacion AS resultado,
                            observacion,
                            COALESCE(fecha_actualizacion, fecha_registro) AS fecha_evaluacion
                        FROM %s
                        WHERE REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') = ?

                        UNION ALL

                        SELECT
                            REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit,
                            'TECNICO',
                            id_item,
                            calificacion AS resultado,
                            observacion,
                            COALESCE(fecha_actualizacion, fecha_registro) AS fecha_evaluacion
                        FROM %s
                        WHERE REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') = ?

                        UNION ALL

                        SELECT
                            REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit,
                            'FINANCIERO',
                            id_item,
                            calificacion AS resultado,
                            observacion,
                            COALESCE(fecha_actualizacion, fecha_registro) AS fecha_evaluacion
                        FROM %s
                        WHERE REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') = ?
                    ) cal
                    ON it.tipo_calificacion = cal.tipo_calificacion AND it.id = cal.id_item
                    ORDER BY
                        CASE it.tipo_calificacion WHEN 'JURIDICO' THEN 1 WHEN 'TECNICO' THEN 2 WHEN 'FINANCIERO' THEN 3 ELSE 9 END,
                        it.numero
                    """
                : """
                    SELECT
                        it.tipo_calificacion,
                        it.numero,
                        it.documento_revisar,
                        it.descripcion,
                        CASE WHEN cal.resultado_subsanacion IS NOT NULL THEN cal.resultado_subsanacion ELSE cal.resultado END AS resultado,
                        CASE WHEN cal.resultado_subsanacion IS NOT NULL THEN cal.observacion_subsanacion ELSE cal.observacion END AS observacion,
                        CASE WHEN cal.resultado_subsanacion IS NOT NULL THEN cal.fecha_subsanacion ELSE cal.fecha_evaluacion END AS fecha_evaluacion
                    FROM (
                        SELECT TOP (1000) 'JURIDICO' AS tipo_calificacion, id, numero, documento_revisar, descripcion FROM %s
                        UNION ALL
                        SELECT 'TECNICO', id, numero, documento_revisar, descripcion FROM %s
                        UNION ALL
                        SELECT 'FINANCIERO', id, numero, documento_revisar, descripcion FROM %s
                    ) it
                    LEFT JOIN (
                        SELECT
                            REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit,
                            'JURIDICO' AS tipo_calificacion,
                            id_item,
                            resultado,
                            observacion,
                            fecha_evaluacion,
                            resultado_subsanacion,
                            observacion_subsanacion,
                            fecha_subsanacion
                        FROM %s
                        WHERE REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') = ?

                        UNION ALL

                        SELECT
                            REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit,
                            'TECNICO',
                            id_item,
                            resultado,
                            observacion,
                            fecha_evaluacion,
                            resultado_subsanacion,
                            observacion_subsanacion,
                            fecha_subsanacion
                        FROM %s
                        WHERE REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') = ?

                        UNION ALL

                        SELECT
                            REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit,
                            'FINANCIERO',
                            id_item,
                            resultado,
                            observacion,
                            fecha_evaluacion,
                            resultado_subsanacion,
                            observacion_subsanacion,
                            fecha_subsanacion
                        FROM %s
                        WHERE REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') = ?
                    ) cal
                    ON it.tipo_calificacion = cal.tipo_calificacion AND it.id = cal.id_item
                    ORDER BY
                        CASE it.tipo_calificacion WHEN 'JURIDICO' THEN 1 WHEN 'TECNICO' THEN 2 WHEN 'FINANCIERO' THEN 3 ELSE 9 END,
                        it.numero
                    """;

        String formattedSql = sql.formatted(
                juridico.itemTable(),
                tecnico.itemTable(),
                financiero.itemTable(),
                juridico.calificacionTable(),
                tecnico.calificacionTable(),
                financiero.calificacionTable()
        );

        return jdbcTemplate.query(formattedSql, new Object[]{normalized, normalized, normalized}, (ResultSet rs, int rowNum) -> {
            Timestamp ts = rs.getTimestamp("fecha_evaluacion");
            String fecha = ts == null ? "" : ts.toLocalDateTime().toLocalDate().format(DateTimeFormatter.ISO_DATE);
            return EvaluationDetail.builder()
                    .tipoCalificacion(rs.getString("tipo_calificacion"))
                    .numero(rs.getObject("numero", Integer.class))
                    .documentoRevisar(rs.getString("documento_revisar"))
                    .descripcion(rs.getString("descripcion"))
                    .resultado(rs.getString("resultado"))
                    .observacion(rs.getString("observacion"))
                    .fechaEvaluacion(fecha)
                    .build();
        });
    }

    private String normalize(String nit) {
        if (nit == null) return null;
        return nit.replaceAll("[^0-9]", "");
    }
}
