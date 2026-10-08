package com.stepcare.core.ocorrencia;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.ocorrencia.dto.OcorrenciaResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}")
public class PacienteOcorrenciaController {

    private final OcorrenciaService ocorrenciaService;
    private final CurrentUserProvider currentUserProvider;

    public PacienteOcorrenciaController(OcorrenciaService ocorrenciaService, CurrentUserProvider currentUserProvider) {
        this.ocorrenciaService = ocorrenciaService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/ocorrencias")
    public List<OcorrenciaResponse> listar(@PathVariable UUID pacienteId) {
        return ocorrenciaService.listarPorPaciente(currentUserProvider.getCurrentUser(), pacienteId);
    }

    public record SosRequest(String mensagem) {
    }

    /** Pedido de socorro: ocorrência crítica sem turno e alerta imediato para a família. */
    @PostMapping("/sos")
    @ResponseStatus(HttpStatus.CREATED)
    public OcorrenciaResponse sos(@PathVariable UUID pacienteId, @RequestBody(required = false) SosRequest request) {
        return ocorrenciaService.sos(currentUserProvider.getCurrentUser(), pacienteId,
                request != null ? request.mensagem() : null);
    }
}
