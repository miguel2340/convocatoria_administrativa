package com.fomag.prestadores.files;

import com.fomag.prestadores.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FilesService {

    // Rutas físicas de las carpetas (según ambiente PHP original)
    private final Path soportesRoot = Paths.get("C:/soportes");
    private final Path subsanacionRoot = Paths.get("E:/subsanacion");
    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final JdbcTemplate jdbcTemplate;
    private static final String FECHA_INICIO = "2025-06-01";

    public enum Area { SOPORTES, SUBSANACION }

    public List<FileEntry> list(Area area, String nit) throws IOException {
        Path root = area == Area.SOPORTES ? soportesRoot : subsanacionRoot;
        if (nit == null || nit.isBlank()) {
            return List.of();
        }
        Path folder = root.resolve(nit).normalize();
        if (!folder.startsWith(root) || !Files.isDirectory(folder)) {
            return List.of();
        }

        try (var stream = Files.list(folder)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(this::toEntry)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }
    }

    public FileResource resolveDownload(String downloadId, Area area) throws IOException {
        byte[] decoded = Base64.getUrlDecoder().decode(downloadId);
        Path path = Paths.get(new String(decoded));

        Path root = area == Area.SOPORTES ? soportesRoot : subsanacionRoot;
        if (root == null || !path.startsWith(root) || !Files.isRegularFile(path)) {
            throw new IOException("Archivo no permitido");
        }
        return new FileResource(path, Files.probeContentType(path));
    }

    private FileEntry toEntry(Path path) {
        try {
            BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
            String downloadId = Base64.getUrlEncoder().encodeToString(path.toString().getBytes());
            return FileEntry.builder()
                    .name(path.getFileName().toString())
                    .sizeBytes(attrs.size())
                    .modified(attrs.lastModifiedTime().toInstant().atZone(ZoneOffset.UTC).toLocalDateTime().format(ISO_FMT))
                    .downloadId(downloadId)
                    .build();
        } catch (IOException e) {
            return null;
        }
    }

    public List<String> authorizedNits(User user) {
        String cargo = user.getCargo() == null ? "" : user.getCargo().toLowerCase();
        return switch (cargo) {
            case "admin" -> jdbcTemplate.query("SELECT DISTINCT nit FROM registro_prestadores WHERE fecha_registro >= ? ORDER BY nit",
                    (rs, rowNum) -> rs.getString("nit"), FECHA_INICIO);
            case "juridico" -> jdbcTemplate.query("""
                    SELECT DISTINCT rp.nit
                    FROM registro_prestadores rp
                    WHERE rp.fecha_registro >= ?
                      AND NOT EXISTS (
                        SELECT 1 FROM (
                           SELECT nit FROM juridico_calificaciones
                           GROUP BY nit HAVING COUNT(*) >= 24
                        ) jc
                        WHERE REPLACE(REPLACE(REPLACE(CAST(jc.nit AS VARCHAR(50)),'-',''),'.',''),' ','')
                              = REPLACE(REPLACE(REPLACE(CAST(rp.nit AS VARCHAR(50)),'-',''),'.',''),' ','')
                      )
                    ORDER BY rp.nit
                    """, (rs, rowNum) -> rs.getString("nit"), FECHA_INICIO);
            case "tecnico" -> jdbcTemplate.query("""
                    SELECT DISTINCT rp.nit
                    FROM registro_prestadores rp
                    WHERE rp.fecha_registro >= ?
                      AND NOT EXISTS (
                        SELECT 1 FROM (
                           SELECT nit FROM tecnico_calificaciones
                           GROUP BY nit HAVING COUNT(*) >= 3
                        ) tc
                        WHERE REPLACE(REPLACE(REPLACE(CAST(tc.nit AS VARCHAR(50)),'-',''),'.',''),' ','')
                              = REPLACE(REPLACE(REPLACE(CAST(rp.nit AS VARCHAR(50)),'-',''),'.',''),' ','')
                      )
                    ORDER BY rp.nit
                    """, (rs, rowNum) -> rs.getString("nit"), FECHA_INICIO);
            case "financiero" -> jdbcTemplate.query("""
                    SELECT DISTINCT rp.nit
                    FROM registro_prestadores rp
                    WHERE rp.fecha_registro >= ?
                      AND NOT EXISTS (
                        SELECT 1 FROM (
                           SELECT nit FROM financiero_calificaciones
                           GROUP BY nit HAVING COUNT(*) >= 1
                        ) fc
                        WHERE REPLACE(REPLACE(REPLACE(CAST(fc.nit AS VARCHAR(50)),'-',''),'.',''),' ','')
                              = REPLACE(REPLACE(REPLACE(CAST(rp.nit AS VARCHAR(50)),'-',''),'.',''),' ','')
                      )
                    ORDER BY rp.nit
                    """, (rs, rowNum) -> rs.getString("nit"), FECHA_INICIO);
            default -> List.of();
        };
    }

    public record FileResource(Path path, String contentType) {}
}
