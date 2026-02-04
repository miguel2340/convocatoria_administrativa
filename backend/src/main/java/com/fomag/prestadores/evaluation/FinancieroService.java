package com.fomag.prestadores.evaluation;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class FinancieroService {

    private final JdbcTemplate jdbc;

    public FinancieroService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private String cleanNit(String nit) {
        return nit == null ? "" : nit.replaceAll("[^0-9]", "");
    }

    public List<Map<String, Object>> findItems() {
        try {
            return jdbc.query("""
                    SELECT TOP (1000)
                           id,
                           numero,
                           descripcion,
                           documento_revisar AS documentoRevisar
                    FROM financiero_items
                    ORDER BY numero
                    """,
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

    public Map<String, Object> findCalificacion(String nit, Integer itemId) {
        String clean = cleanNit(nit);
        try {
            List<Map<String, Object>> rows = jdbc.query("""
                    SELECT ISNULL(resultado,'')   AS resultado,
                           ISNULL(observacion,'') AS observacion
                    FROM financiero_calificaciones
                    WHERE REPLACE(REPLACE(REPLACE(nit,'-',''),'.',''),' ','') = ?
                      AND id_item = ?
                    """,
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

    public void saveCalificacion(String nit, Integer itemId, String resultado, String observacion, String usuario) {
        String clean = cleanNit(nit);
        if (!StringUtils.hasText(clean) || itemId == null) return;

        jdbc.update("""
            MERGE financiero_calificaciones AS tgt
            USING (SELECT ? AS nit, ? AS id_item) AS src
              ON REPLACE(REPLACE(REPLACE(tgt.nit,'-',''),'.',''),' ','') = src.nit
             AND tgt.id_item = src.id_item
            WHEN MATCHED THEN
                UPDATE SET resultado = ?, observacion = ?, fecha_evaluacion = GETDATE(), usuario = ?
            WHEN NOT MATCHED THEN
                INSERT (nit, id_item, resultado, observacion, fecha_evaluacion, usuario)
                VALUES (?, ?, ?, ?, GETDATE(), ?);
        """, clean, itemId, resultado, observacion, usuario,
                clean, itemId, resultado, observacion, usuario);
    }
}
