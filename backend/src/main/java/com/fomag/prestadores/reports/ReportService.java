package com.fomag.prestadores.reports;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final JdbcTemplate jdbcTemplate;

    public void writeUpdatesTsv(LocalDate start, LocalDate end, PrintWriter writer) {
        writer.println("ID Evento\tNIT\tEvento\tMensaje\tFecha Evento");

        String sql = """
            SELECT id_evento, nit, evento, mensaje, fecha_evento
            FROM eventos_actualizacion
            WHERE fecha_evento >= ? AND fecha_evento < DATEADD(DAY,1,?)
            ORDER BY fecha_evento
            """;

        jdbcTemplate.query(sql, new Object[]{start, end}, (rs) -> {
            while (rs.next()) {
                writeRow(rs, writer);
            }
            return null;
        });
    }

    public void writeRegistrationsTsv(LocalDate start, LocalDate end, PrintWriter writer) {
        writer.println("ID\tNIT\tNombre representante\tEvento\tFecha");

        String sql = """
            SELECT id, nit, nombre_representante, evento, fecha
            FROM evento_registro
            WHERE fecha >= ? AND fecha < DATEADD(DAY,1,?) AND evento = 'registro'
            ORDER BY fecha DESC
            """;

        jdbcTemplate.query(sql, new Object[]{start, end}, (rs) -> {
            while (rs.next()) {
                Integer id = rs.getInt("id");
                String nit = rs.getString("nit");
                String nombre = rs.getString("nombre_representante");
                String evento = rs.getString("evento");
                Object fechaObj = rs.getObject("fecha");
                String fechaStr = fechaObj == null ? "" : fechaObj.toString().replace('T', ' ');

                writer.println(String.join("\t",
                        n(id), n(nit), n(nombre), n(evento), n(fechaStr)
                ));
            }
            return null;
        });
    }

    private void writeRow(ResultSet rs, PrintWriter writer) {
        try {
            Integer id = rs.getInt("id_evento");
            String nit = rs.getString("nit");
            String evento = rs.getString("evento");
            String mensaje = rs.getString("mensaje");
            Object fechaObj = rs.getObject("fecha_evento");
            String fechaStr;
            if (fechaObj instanceof LocalDateTime ldt) {
                fechaStr = ldt.toString().replace('T', ' ');
            } else {
                fechaStr = String.valueOf(fechaObj);
            }

            writer.println(String.join("\t",
                    n(id),
                    n(nit),
                    n(evento),
                    n(clean(mensaje)),
                    n(fechaStr)
            ));
        } catch (Exception e) {
            throw new RuntimeException("Error al escribir fila", e);
        }
    }

    private String n(Object o) {
        return o == null ? "" : o.toString();
    }

    private String clean(String msg) {
        if (msg == null) return "";
        return msg.replace("\r", " ").replace("\n", " ");
    }
}
