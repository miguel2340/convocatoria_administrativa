package com.fomag.prestadores.evaluation;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/evaluation")
@RequiredArgsConstructor
public class EvaluationController {

    private final EvaluationService service;

    @GetMapping("/summary")
    public List<EvaluationSummary> summary(
            Authentication auth,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "estado", required = false) String estado
    ) {
        return service.findSummary(search, estado, EvaluationAuthUtils.isAdmin(auth));
    }

    @GetMapping("/detail")
    @ResponseStatus(HttpStatus.OK)
    public List<EvaluationDetail> detail(Authentication auth, @RequestParam("nit") String nit) {
        return service.findDetail(nit, EvaluationAuthUtils.isAdmin(auth));
    }
}
