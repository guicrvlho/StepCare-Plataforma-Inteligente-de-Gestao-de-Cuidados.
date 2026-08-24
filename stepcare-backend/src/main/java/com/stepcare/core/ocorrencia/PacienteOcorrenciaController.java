package com.stepcare.core.ocorrencia;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.ocorrencia.dto.OcorrenciaResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}/ocorrencias")
public class PacienteOcorrenciaController {

    private final OcorrenciaService ocorrenciaService;
    private final CurrentUserProvider currentUserProvider;

    public PacienteOcorrenciaController(OcorrenciaService ocorrenciaService, CurrentUserProvider currentUserProvider) {
        this.ocorrenciaService = ocorrenciaService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<OcorrenciaResponse> listar(@PathVariable UUID pacienteId) {
        return ocorrenciaService.listarPorPaciente(currentUserProvider.getCurrentUser(), pacienteId);
    }
}
