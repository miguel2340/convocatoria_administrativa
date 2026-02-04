package com.fomag.prestadores.files;

import com.fomag.prestadores.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FilesController {

    private final FilesService filesService;

    @GetMapping("/authorized-nits")
    public List<String> authorized(Authentication auth) {
        User user = (User) auth.getPrincipal();
        return filesService.authorizedNits(user);
    }

    @GetMapping("/search")
    public List<FileEntry> search(
            @RequestParam("type") String type,
            @RequestParam("nit") String nit,
            Authentication auth) throws IOException {
        FilesService.Area area = parseArea(type);
        User user = (User) auth.getPrincipal();
        if (!isAllowed(user, nit)) {
            throw new ForbiddenException();
        }
        return filesService.list(area, nit);
    }

    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@RequestParam("id") String downloadId,
                                           @RequestParam("type") String type,
                                           @RequestParam("nit") String nit,
                                           Authentication auth) throws IOException {
        User user = (User) auth.getPrincipal();
        if (!isAllowed(user, nit)) {
            throw new ForbiddenException();
        }
        FilesService.Area area = parseArea(type);
        var resource = filesService.resolveDownload(downloadId, area);

        byte[] data = Files.readAllBytes(resource.path());
        String contentType = resource.contentType() != null ? resource.contentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.path().getFileName() + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(data.length)
                .body(data);
    }

    private boolean isAllowed(User user, String nit) {
        if (user.getCargo() != null && user.getCargo().equalsIgnoreCase("admin")) return true;
        return filesService.authorizedNits(user).stream()
                .anyMatch(n -> n.replaceAll("[^0-9]", "").equals(nit.replaceAll("[^0-9]", "")));
    }

    private FilesService.Area parseArea(String type) {
        return "subsanacion".equalsIgnoreCase(type)
                ? FilesService.Area.SUBSANACION
                : FilesService.Area.SOPORTES;
    }

    @ResponseStatus(HttpStatus.FORBIDDEN)
    private static class ForbiddenException extends RuntimeException { }
}
