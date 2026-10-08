package com.stepcare.core.paciente;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.paciente.dto.AtualizarPacienteRequest;
import com.stepcare.core.paciente.dto.CriarPacienteRequest;
import com.stepcare.core.paciente.dto.PacienteResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes")
public class PacienteController {

    private final PacienteService pacienteService;
    private final CurrentUserProvider currentUserProvider;

    public PacienteController(PacienteService pacienteService, CurrentUserProvider currentUserProvider) {
        this.pacienteService = pacienteService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public ResponseEntity<PacienteResponse> criar(@Valid @RequestBody CriarPacienteRequest request) {
        PacienteResponse response = pacienteService.criar(currentUserProvider.getCurrentUser(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<PacienteResponse> listar() {
        return pacienteService.listar(currentUserProvider.getCurrentUser());
    }

    @GetMapping("/{id}")
    public PacienteResponse buscar(@PathVariable UUID id) {
        return pacienteService.buscar(currentUserProvider.getCurrentUser(), id);
    }

    @PutMapping("/{id}")
    public PacienteResponse atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarPacienteRequest request) {
        return pacienteService.atualizar(currentUserProvider.getCurrentUser(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> inativar(@PathVariable UUID id) {
        pacienteService.inativar(currentUserProvider.getCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }

    public record AcessoPacienteRequest(String email, String senha) {
    }

    @PostMapping("/{id}/acesso")
    public ResponseEntity<PacienteResponse> criarAcesso(@PathVariable UUID id, @RequestBody AcessoPacienteRequest request) {
        PacienteResponse response = pacienteService.criarAcessoPaciente(currentUserProvider.getCurrentUser(), id,
                request.email(), request.senha());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
