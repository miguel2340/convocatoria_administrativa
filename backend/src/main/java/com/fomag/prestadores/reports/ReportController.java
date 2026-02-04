package com.fomag.prestadores.reports;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.PrintWriter;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/updates")
    public void downloadUpdates(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            HttpServletResponse response) {

        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"eventos_actualizacion.csv\"");

        try (PrintWriter writer = response.getWriter()) {
            reportService.writeUpdatesTsv(start, end, writer);
            writer.flush();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar el reporte", e);
        }
    }

    @GetMapping("/registrations")
    public void downloadRegistrations(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            HttpServletResponse response) {

        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"evento_registro.csv\"");

        try (PrintWriter writer = response.getWriter()) {
            reportService.writeRegistrationsTsv(start, end, writer);
            writer.flush();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar el reporte", e);
        }
    }
}
