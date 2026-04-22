package com.fomag.prestadores.evaluation;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;

abstract class BaseAreaEvaluationService {

    private final String area;
    protected final JdbcTemplate jdbc;

    protected BaseAreaEvaluationService(String area, JdbcTemplate jdbc) {
        this.area = area;
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> findItems(boolean admin) {
        EvaluationTableNames tables = EvaluationTableResolver.resolve(area, admin);
        try {
            return jdbc.query("""
                    SELECT TOP (1000)
                           id,
                           numero,
                           descripcion,
                           documento_revisar AS documentoRevisar
                    FROM %s
                    ORDER BY numero
                    """.formatted(tables.itemTable()),
                    (rs, rowNum) -> Map.of(
                            "id", rs.getInt("id"),
                            "numero", rs.getInt("numero"),
                            "descripcion", rs.getString("descripcion"),
                            "documentoRevisar", rs.getString("documentoRevisar")
                    ));
        } catch (DataAccessException ex) {
            return Collections.emptyList();
        }
    }

    public Map<String, Object> findCalificacion(String nit, Integer itemId, boolean admin) {
        String clean = cleanNit(nit);
        if (!StringUtils.hasText(clean) || itemId == null) {
            return Map.of("resultado", "", "observacion", "");
        }

        EvaluationTableNames tables = EvaluationTableResolver.resolve(area, admin);
        String sql = admin
                ? """
                    SELECT ISNULL(calificacion,'') AS resultado,
                           ISNULL(observacion,'') AS observacion
                    FROM %s
                    WHERE REPLACE(REPLACE(REPLACE(nit,'-',''),'.',''),' ','') = ?
                      AND id_item = ?
                    """
                : """
                    SELECT ISNULL(resultado,'')   AS resultado,
                           ISNULL(observacion,'') AS observacion
                    FROM %s
                    WHERE REPLACE(REPLACE(REPLACE(nit,'-',''),'.',''),' ','') = ?
                      AND id_item = ?
                    """;

        try {
            List<Map<String, Object>> rows = jdbc.query(sql.formatted(tables.calificacionTable()),
                    (rs, rowNum) -> Map.of(
                            "resultado", rs.getString("resultado"),
                            "observacion", rs.getString("observacion")
                    ),
                    clean, itemId);
            if (rows.isEmpty()) {
                return Map.of("resultado", "", "observacion", "");
            }
            return rows.get(0);
        } catch (DataAccessException ex) {
            return Map.of("resultado", "", "observacion", "");
        }
    }

    @Transactional
    public void saveCalificacion(String nit, Integer itemId, String resultado, String observacion, String usuario, boolean admin) {
        String clean = cleanNit(nit);
        if (!StringUtils.hasText(clean) || itemId == null) {
            return;
        }

        if (admin) {
            saveSoftwareCalificacion(clean, itemId, normalizeResultado(resultado), normalizeObservacion(observacion), usuario);
            return;
        }

        saveTraditionalCalificacion(clean, itemId, resultado, observacion, usuario);
    }

    private void saveTraditionalCalificacion(String nit, Integer itemId, String resultado, String observacion, String usuario) {
        EvaluationTableNames tables = EvaluationTableResolver.resolve(area, false);
        jdbc.update("""
            MERGE %s AS tgt
            USING (SELECT ? AS nit, ? AS id_item) AS src
              ON REPLACE(REPLACE(REPLACE(tgt.nit,'-',''),'.',''),' ','') = src.nit
             AND tgt.id_item = src.id_item
            WHEN MATCHED THEN
                UPDATE SET resultado = ?, observacion = ?, fecha_evaluacion = GETDATE(), usuario = ?
            WHEN NOT MATCHED THEN
                INSERT (nit, id_item, resultado, observacion, fecha_evaluacion, usuario)
                VALUES (?, ?, ?, ?, GETDATE(), ?);
        """.formatted(tables.calificacionTable()), nit, itemId, resultado, observacion, usuario,
                nit, itemId, resultado, observacion, usuario);
    }

    private void saveSoftwareCalificacion(String nit, Integer itemId, String calificacion, String observacion, String usuario) {
        EvaluationTableNames tables = EvaluationTableResolver.resolve(area, true);
        List<StoredCalificacion> rows = jdbc.query("""
                SELECT TOP (1)
                       id,
                       calificacion,
                       observacion
                FROM %s
                WHERE REPLACE(REPLACE(REPLACE(nit,'-',''),'.',''),' ','') = ?
                  AND id_item = ?
                """.formatted(tables.calificacionTable()),
                (rs, rowNum) -> new StoredCalificacion(
                        rs.getInt("id"),
                        rs.getString("calificacion"),
                        rs.getString("observacion")
                ),
                nit, itemId);

        if (!rows.isEmpty()) {
            StoredCalificacion previous = rows.get(0);
            jdbc.update("""
                    UPDATE %s
                    SET calificacion = ?,
                        observacion = ?,
                        usuario = ?,
                        fecha_actualizacion = GETDATE()
                    WHERE id = ?
                    """.formatted(tables.calificacionTable()),
                    calificacion, observacion, usuario, previous.id());
            insertTrace(tables, previous.id(), itemId, nit,
                    previous.calificacion(), calificacion,
                    previous.observacion(), observacion,
                    usuario, "ACTUALIZACION");
            return;
        }

        Integer idCalificacion = jdbc.queryForObject("""
                INSERT INTO %s (id_item, nit, calificacion, observacion, usuario, fecha_registro)
                OUTPUT INSERTED.id
                VALUES (?, ?, ?, ?, ?, GETDATE())
                """.formatted(tables.calificacionTable()),
                Integer.class,
                itemId, nit, calificacion, observacion, usuario);

        if (idCalificacion != null) {
            insertTrace(tables, idCalificacion, itemId, nit,
                    null, calificacion,
                    null, observacion,
                    usuario, "CREACION");
        }
    }

    private void insertTrace(EvaluationTableNames tables,
                             Integer idCalificacion,
                             Integer itemId,
                             String nit,
                             String calificacionAnterior,
                             String calificacionNueva,
                             String observacionAnterior,
                             String observacionNueva,
                             String usuario,
                             String tipoAccion) {
        if (tables.trazaTable() == null) {
            return;
        }
        jdbc.update("""
                INSERT INTO %s (
                    id_calificacion,
                    id_item,
                    nit,
                    calificacion_anterior,
                    calificacion_nueva,
                    observacion_anterior,
                    observacion_nueva,
                    usuario_accion,
                    fecha_accion,
                    tipo_accion
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, GETDATE(), ?)
                """.formatted(tables.trazaTable()),
                idCalificacion,
                itemId,
                nit,
                calificacionAnterior,
                calificacionNueva,
                observacionAnterior,
                observacionNueva,
                usuario,
                tipoAccion);
    }

    private String cleanNit(String nit) {
        return nit == null ? "" : nit.replaceAll("[^0-9]", "");
    }

    private String normalizeResultado(String resultado) {
        return resultado == null ? "" : resultado.trim();
    }

    private String normalizeObservacion(String observacion) {
        return StringUtils.hasText(observacion) ? observacion.trim() : null;
    }

    private record StoredCalificacion(Integer id, String calificacion, String observacion) {
    }
}
