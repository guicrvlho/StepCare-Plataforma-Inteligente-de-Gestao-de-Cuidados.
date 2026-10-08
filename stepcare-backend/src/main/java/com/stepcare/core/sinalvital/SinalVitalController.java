package com.stepcare.core.sinalvital;

import com.stepcare.common.security.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}/sinais")
public class SinalVitalController {

    private final SinalVitalService service;
    private final CurrentUserProvider currentUserProvider;

    public SinalVitalController(SinalVitalService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SinalVitalService.SinalResponse registrar(@PathVariable UUID pacienteId,
                                                     @RequestBody SinalVitalService.RegistrarRequest request) {
        return service.registrar(currentUserProvider.getCurrentUser(), pacienteId, request);
    }

    @GetMapping
    public List<SinalVitalService.SinalResponse> listar(@PathVariable UUID pacienteId,
                                                        @RequestParam(required = false) Integer dias) {
        return service.listar(currentUserProvider.getCurrentUser(), pacienteId, dias);
    }
}
