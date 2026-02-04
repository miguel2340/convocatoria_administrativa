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
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EvaluationService {

    private static final LocalDate BASE_DATE = LocalDate.of(2025, 6, 6);
    private final JdbcTemplate jdbcTemplate;

    public List<EvaluationSummary> findSummary(String searchNit, String estado) {
        String search = normalize(searchNit);

        String innerSelect = """
            SELECT 
                n.nit_normalizado AS nit,
                ISNULL(j.cant_juridico, 0) AS juridico,
                ISNULL(t.cant_tecnico, 0) AS tecnico,
                ISNULL(f.cant_financiero, 0) AS financiero,
                CASE 
                    WHEN ISNULL(j.cant_juridico, 0) = 24 
                     AND ISNULL(t.cant_tecnico, 0) = 3
                     AND ISNULL(f.cant_financiero, 0) = 1
                        THEN 'CALIFICADO'
                    WHEN ISNULL(j.cant_juridico, 0) = 0
                     AND ISNULL(t.cant_tecnico, 0) = 0
                     AND ISNULL(f.cant_financiero, 0) = 0
                        THEN 'NO CALIFICADO'
                    ELSE 'PARCIALMENTE CALIFICADO'
                END AS estado_calificacion
            FROM nits_inscritos n
            LEFT JOIN cal_juridico j ON n.nit_normalizado = j.nit_normalizado
            LEFT JOIN cal_tecnico t ON n.nit_normalizado = t.nit_normalizado
            LEFT JOIN cal_financiero f ON n.nit_normalizado = f.nit_normalizado
            """;

        StringBuilder sql = new StringBuilder("""
            WITH nits_inscritos AS (
                SELECT DISTINCT REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit_normalizado
                FROM registro_prestadores
                WHERE fecha_registro >= ?
            ),
            cal_juridico AS (
                SELECT REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit_normalizado, COUNT(*) AS cant_juridico
                FROM juridico_calificaciones
                GROUP BY REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '')
            ),
            cal_tecnico AS (
                SELECT REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit_normalizado, COUNT(*) AS cant_tecnico
                FROM tecnico_calificaciones
                GROUP BY REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '')
            ),
            cal_financiero AS (
                SELECT REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') AS nit_normalizado, COUNT(*) AS cant_financiero
                FROM financiero_calificaciones
                GROUP BY REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '')
            )
            SELECT * FROM (
        """).append(innerSelect).append("\n) Q WHERE 1=1");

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

    public List<EvaluationDetail> findDetail(String nit) {
        String normalized = normalize(nit);
        if (normalized == null || normalized.isEmpty()) {
            return List.of();
        }

        String sql = """
            SELECT
                it.tipo_calificacion,
                it.numero,
                it.documento_revisar,
                it.descripcion,
                CASE WHEN cal.resultado_subsanacion IS NOT NULL THEN cal.resultado_subsanacion ELSE cal.resultado END AS resultado,
                CASE WHEN cal.resultado_subsanacion IS NOT NULL THEN cal.observacion_subsanacion ELSE cal.observacion END AS observacion,
                CASE WHEN cal.resultado_subsanacion IS NOT NULL THEN cal.fecha_subsanacion ELSE cal.fecha_evaluacion END AS fecha_evaluacion
            FROM (
                SELECT TOP (1000) 'JURIDICO' AS tipo_calificacion, id, numero, documento_revisar, descripcion FROM juridico_items
                UNION ALL
                SELECT 'TECNICO', id, numero, documento_revisar, descripcion FROM tecnico_items
                UNION ALL
                SELECT 'FINANCIERO', id, numero, documento_revisar, descripcion FROM financiero_items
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
                FROM juridico_calificaciones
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
                FROM tecnico_calificaciones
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
                FROM financiero_calificaciones
                WHERE REPLACE(REPLACE(REPLACE(nit, ' ', ''), '-', ''), '.', '') = ?
            ) cal
            ON it.tipo_calificacion = cal.tipo_calificacion AND it.id = cal.id_item
            ORDER BY
                CASE it.tipo_calificacion WHEN 'JURIDICO' THEN 1 WHEN 'TECNICO' THEN 2 WHEN 'FINANCIERO' THEN 3 ELSE 9 END,
                it.numero
            """;

        return jdbcTemplate.query(sql, new Object[]{normalized, normalized, normalized}, (ResultSet rs, int rowNum) -> {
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
