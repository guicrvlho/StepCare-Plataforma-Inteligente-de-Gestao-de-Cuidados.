package com.stepcare.core.relatorio;

import com.stepcare.common.security.CurrentUserProvider;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}")
public class RelatorioController {

    private final RelatorioService service;
    private final CurrentUserProvider currentUserProvider;

    public RelatorioController(RelatorioService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/resumo-dia")
    public RelatorioService.ResumoDia resumoDia(@PathVariable UUID pacienteId,
                                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return service.resumoDia(currentUserProvider.getCurrentUser(), pacienteId, data);
    }

    @GetMapping("/relatorio")
    public RelatorioService.Relatorio relatorio(@PathVariable UUID pacienteId,
                                                @RequestParam(defaultValue = "7") int dias) {
        return service.relatorio(currentUserProvider.getCurrentUser(), pacienteId, dias);
    }
}
