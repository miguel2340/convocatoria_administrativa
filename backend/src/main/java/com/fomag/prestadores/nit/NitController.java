package com.fomag.prestadores.nit;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/nit")
@RequiredArgsConstructor
public class NitController {

    private final NitService nitService;

    @GetMapping("/exists")
    public boolean exists(@RequestParam("nit") String nit) {
        return nitService.exists(clean(nit));
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody NitPasswordRequest request) {
        nitService.changePassword(clean(request.nit()), request.password());
    }

    private String clean(String nit) {
        return nit == null ? "" : nit.replaceAll("[^0-9]", "");
    }

    public record NitPasswordRequest(
            @NotBlank String nit,
            @NotBlank String password
    ) {}
}
