package com.stepcare.core.checkin;

import com.stepcare.common.security.CurrentUserProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}/checkin")
public class CheckinController {

    private final CheckinService checkinService;
    private final CurrentUserProvider currentUserProvider;

    public CheckinController(CheckinService checkinService, CurrentUserProvider currentUserProvider) {
        this.checkinService = checkinService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public CheckinService.StatusResponse consultar(@PathVariable UUID pacienteId) {
        return checkinService.consultar(currentUserProvider.getCurrentUser(), pacienteId);
    }

    @PutMapping
    public CheckinService.StatusResponse configurar(@PathVariable UUID pacienteId,
                                                    @RequestBody CheckinService.ConfigRequest request) {
        return checkinService.configurar(currentUserProvider.getCurrentUser(), pacienteId, request);
    }

    /** "Estou bem": responde o check-in de hoje. */
    @PostMapping
    public CheckinService.StatusResponse responder(@PathVariable UUID pacienteId) {
        return checkinService.responder(currentUserProvider.getCurrentUser(), pacienteId);
    }
}
