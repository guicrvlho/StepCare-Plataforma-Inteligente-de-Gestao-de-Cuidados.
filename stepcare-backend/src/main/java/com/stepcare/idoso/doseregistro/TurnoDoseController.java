package com.stepcare.idoso.doseregistro;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.idoso.doseregistro.dto.DoseResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/turnos/{turnoId}/doses")
public class TurnoDoseController {

    private final DoseRegistroService doseRegistroService;
    private final CurrentUserProvider currentUserProvider;

    public TurnoDoseController(DoseRegistroService doseRegistroService, CurrentUserProvider currentUserProvider) {
        this.doseRegistroService = doseRegistroService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<DoseResponse> listar(@PathVariable UUID turnoId) {
        return doseRegistroService.listarPorTurno(currentUserProvider.getCurrentUser(), turnoId);
    }
}
