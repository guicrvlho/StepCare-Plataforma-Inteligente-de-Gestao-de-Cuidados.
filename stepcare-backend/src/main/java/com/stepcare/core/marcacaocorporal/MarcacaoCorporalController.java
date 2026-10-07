package com.stepcare.core.marcacaocorporal;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.marcacaocorporal.dto.CriarMarcacaoCorporalRequest;
import com.stepcare.core.marcacaocorporal.dto.MarcacaoCorporalResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}/marcacoes-corporais")
public class MarcacaoCorporalController {

    private final MarcacaoCorporalService marcacaoCorporalService;
    private final CurrentUserProvider currentUserProvider;

    public MarcacaoCorporalController(MarcacaoCorporalService marcacaoCorporalService, CurrentUserProvider currentUserProvider) {
        this.marcacaoCorporalService = marcacaoCorporalService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public ResponseEntity<MarcacaoCorporalResponse> criar(@PathVariable UUID pacienteId,
                                                             @Valid @RequestBody CriarMarcacaoCorporalRequest request) {
        MarcacaoCorporalResponse response = marcacaoCorporalService.criar(currentUserProvider.getCurrentUser(), pacienteId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<MarcacaoCorporalResponse> listar(@PathVariable UUID pacienteId) {
        return marcacaoCorporalService.listarPorPaciente(currentUserProvider.getCurrentUser(), pacienteId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID pacienteId, @PathVariable UUID id) {
        marcacaoCorporalService.remover(currentUserProvider.getCurrentUser(), pacienteId, id);
        return ResponseEntity.noContent().build();
    }
}
