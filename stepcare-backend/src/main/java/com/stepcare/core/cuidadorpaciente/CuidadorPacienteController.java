package com.stepcare.core.cuidadorpaciente;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.cuidadorpaciente.dto.CuidadorPacienteResponse;
import com.stepcare.core.cuidadorpaciente.dto.VincularCuidadorRequest;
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
@RequestMapping("/api/pacientes/{pacienteId}/cuidadores")
public class CuidadorPacienteController {

    private final CuidadorPacienteService cuidadorPacienteService;
    private final CurrentUserProvider currentUserProvider;

    public CuidadorPacienteController(CuidadorPacienteService cuidadorPacienteService, CurrentUserProvider currentUserProvider) {
        this.cuidadorPacienteService = cuidadorPacienteService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public ResponseEntity<CuidadorPacienteResponse> vincular(@PathVariable UUID pacienteId,
                                                               @Valid @RequestBody VincularCuidadorRequest request) {
        CuidadorPacienteResponse response = cuidadorPacienteService.vincular(currentUserProvider.getCurrentUser(), pacienteId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<CuidadorPacienteResponse> listar(@PathVariable UUID pacienteId) {
        return cuidadorPacienteService.listarPorPaciente(currentUserProvider.getCurrentUser(), pacienteId);
    }

    @DeleteMapping("/{cuidadorId}")
    public ResponseEntity<Void> desvincular(@PathVariable UUID pacienteId, @PathVariable UUID cuidadorId) {
        cuidadorPacienteService.desvincular(currentUserProvider.getCurrentUser(), pacienteId, cuidadorId);
        return ResponseEntity.noContent().build();
    }
}
