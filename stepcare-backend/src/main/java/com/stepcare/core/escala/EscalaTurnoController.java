package com.stepcare.core.escala;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.escala.dto.CriarEscalaRequest;
import com.stepcare.core.escala.dto.EscalaResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/escalas")
public class EscalaTurnoController {

    private final EscalaTurnoService escalaTurnoService;
    private final CurrentUserProvider currentUserProvider;

    public EscalaTurnoController(EscalaTurnoService escalaTurnoService, CurrentUserProvider currentUserProvider) {
        this.escalaTurnoService = escalaTurnoService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public ResponseEntity<List<EscalaResponse>> criar(@Valid @RequestBody CriarEscalaRequest request) {
        List<EscalaResponse> criados = escalaTurnoService.criar(currentUserProvider.getCurrentUser(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(criados);
    }

    @GetMapping
    public List<EscalaResponse> listar(
            @RequestParam(required = false) UUID cuidadorId,
            @RequestParam(required = false) UUID pacienteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant ate) {
        return escalaTurnoService.listar(currentUserProvider.getCurrentUser(), cuidadorId, pacienteId, de, ate);
    }

    @PutMapping("/{id}")
    public EscalaResponse atualizar(@PathVariable UUID id, @Valid @RequestBody CriarEscalaRequest request) {
        return escalaTurnoService.atualizar(currentUserProvider.getCurrentUser(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable UUID id) {
        escalaTurnoService.excluir(currentUserProvider.getCurrentUser(), id);
    }
}
