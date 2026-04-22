package com.fomag.prestadores.evaluation;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/financiero")
public class FinancieroController {

    private final FinancieroService service;

    public FinancieroController(FinancieroService service) {
        this.service = service;
    }

    @GetMapping("/items")
    public ResponseEntity<?> items(Authentication auth) {
        return ResponseEntity.ok(service.findItems(EvaluationAuthUtils.isAdmin(auth)));
    }

    @GetMapping("/calificacion")
    public ResponseEntity<?> calificacion(Authentication auth,
                                          @RequestParam("nit") String nit,
                                          @RequestParam("itemId") Integer itemId) {
        Map<String, Object> data = service.findCalificacion(nit, itemId, EvaluationAuthUtils.isAdmin(auth));
        return ResponseEntity.ok(data);
    }

    @PostMapping("/calificacion")
    public ResponseEntity<?> guardar(@RequestBody CalificacionRequest req, Authentication auth) {
        String usuario = auth != null ? auth.getName() : "api";
        service.saveCalificacion(
                req.nit(),
                req.itemId(),
                req.resultado(),
                req.observacion(),
                usuario,
                EvaluationAuthUtils.isAdmin(auth)
        );
        return ResponseEntity.ok().build();
    }

    public record CalificacionRequest(String nit, Integer itemId, String resultado, String observacion) {}
}
