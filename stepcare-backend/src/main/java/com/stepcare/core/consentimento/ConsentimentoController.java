package com.stepcare.core.consentimento;

import com.stepcare.common.security.CurrentUserProvider;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}/consentimento")
public class ConsentimentoController {

    private final ConsentimentoService service;
    private final CurrentUserProvider currentUserProvider;

    public ConsentimentoController(ConsentimentoService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    public record RegistrarRequest(Consentimento.Forma forma) {
    }

    @GetMapping
    public ConsentimentoService.StatusResponse status(@PathVariable UUID pacienteId) {
        return service.status(currentUserProvider.getCurrentUser(), pacienteId);
    }

    @PostMapping
    public ConsentimentoService.StatusResponse registrar(@PathVariable UUID pacienteId,
                                                         @RequestBody(required = false) RegistrarRequest request) {
        return service.registrar(currentUserProvider.getCurrentUser(), pacienteId, request != null ? request.forma() : null);
    }

    @DeleteMapping
    public ConsentimentoService.StatusResponse revogar(@PathVariable UUID pacienteId) {
        return service.revogar(currentUserProvider.getCurrentUser(), pacienteId);
    }
}
