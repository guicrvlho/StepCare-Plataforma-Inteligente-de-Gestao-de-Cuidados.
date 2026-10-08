package com.stepcare.core.turno;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.turno.dto.AbrirTurnoRequest;
import com.stepcare.core.turno.dto.FecharTurnoRequest;
import com.stepcare.core.turno.dto.TurnoResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/turnos")
public class TurnoController {

    private final TurnoService turnoService;
    private final CurrentUserProvider currentUserProvider;

    public TurnoController(TurnoService turnoService, CurrentUserProvider currentUserProvider) {
        this.turnoService = turnoService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/abrir")
    public ResponseEntity<TurnoResponse> abrir(@Valid @RequestBody AbrirTurnoRequest request) {
        TurnoResponse response = turnoService.abrir(currentUserProvider.getCurrentUser(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}/fechar")
    public TurnoResponse fechar(@PathVariable UUID id, @RequestBody(required = false) FecharTurnoRequest request) {
        FecharTurnoRequest corpo = request != null ? request : new FecharTurnoRequest(null);
        return turnoService.fechar(currentUserProvider.getCurrentUser(), id, corpo);
    }

    @GetMapping
    public List<TurnoResponse> listar(@RequestParam UUID pacienteId, @RequestParam(required = false) StatusTurno status) {
        return turnoService.listar(currentUserProvider.getCurrentUser(), pacienteId, status);
    }

    /** 204 quando o paciente ainda não tem turno encerrado. */
    @GetMapping("/ultima-passagem")
    public ResponseEntity<TurnoResponse> ultimaPassagem(@RequestParam UUID pacienteId) {
        return turnoService.ultimaPassagem(currentUserProvider.getCurrentUser(), pacienteId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/{id}")
    public TurnoResponse buscar(@PathVariable UUID id) {
        return turnoService.buscar(currentUserProvider.getCurrentUser(), id);
    }
}
