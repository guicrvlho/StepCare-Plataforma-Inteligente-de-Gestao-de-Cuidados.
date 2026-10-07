package com.stepcare.core.familia;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.familia.dto.AutocuidadoRequest;
import com.stepcare.core.familia.dto.CriarFamiliaRequest;
import com.stepcare.core.familia.dto.FamiliaResponse;
import com.stepcare.core.familia.dto.OnboardingResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/familias")
public class FamiliaController {

    private final FamiliaService familiaService;
    private final CurrentUserProvider currentUserProvider;

    public FamiliaController(FamiliaService familiaService, CurrentUserProvider currentUserProvider) {
        this.familiaService = familiaService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public ResponseEntity<OnboardingResponse> criar(@Valid @RequestBody CriarFamiliaRequest request) {
        OnboardingResponse response = familiaService.criarFamilia(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/autocuidado")
    public ResponseEntity<OnboardingResponse> criarAutocuidado(@Valid @RequestBody AutocuidadoRequest request) {
        OnboardingResponse response = familiaService.criarAutocuidado(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/me")
    public FamiliaResponse minhaFamilia() {
        return familiaService.buscarMinhaFamilia(currentUserProvider.getCurrentUser());
    }
}
