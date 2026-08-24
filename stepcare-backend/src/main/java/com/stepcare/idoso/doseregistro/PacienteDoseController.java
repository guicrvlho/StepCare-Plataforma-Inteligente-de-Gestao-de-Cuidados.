package com.stepcare.idoso.doseregistro;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.idoso.doseregistro.dto.DosePendenteResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}/doses")
public class PacienteDoseController {

    private final DoseRegistroService doseRegistroService;
    private final CurrentUserProvider currentUserProvider;

    public PacienteDoseController(DoseRegistroService doseRegistroService, CurrentUserProvider currentUserProvider) {
        this.doseRegistroService = doseRegistroService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/pendentes")
    public List<DosePendenteResponse> listarPendentes(@PathVariable UUID pacienteId) {
        return doseRegistroService.listarPendentesHoje(currentUserProvider.getCurrentUser(), pacienteId);
    }
}
