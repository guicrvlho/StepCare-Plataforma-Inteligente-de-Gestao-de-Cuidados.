package com.stepcare.idoso.medicamento;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.idoso.medicamento.dto.AtualizarEstoqueRequest;
import com.stepcare.idoso.medicamento.dto.AtualizarMedicamentoRequest;
import com.stepcare.idoso.medicamento.dto.EstoqueResponse;
import com.stepcare.idoso.medicamento.dto.MedicamentoResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/medicamentos")
public class MedicamentoController {

    private final MedicamentoService medicamentoService;
    private final CurrentUserProvider currentUserProvider;

    public MedicamentoController(MedicamentoService medicamentoService, CurrentUserProvider currentUserProvider) {
        this.medicamentoService = medicamentoService;
        this.currentUserProvider = currentUserProvider;
    }

    @PutMapping("/{id}")
    public MedicamentoResponse atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarMedicamentoRequest request) {
        return medicamentoService.atualizar(currentUserProvider.getCurrentUser(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> inativar(@PathVariable UUID id) {
        medicamentoService.inativar(currentUserProvider.getCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/estoque")
    public EstoqueResponse buscarEstoque(@PathVariable UUID id) {
        return medicamentoService.buscarEstoque(currentUserProvider.getCurrentUser(), id);
    }

    @PutMapping("/{id}/estoque")
    public EstoqueResponse atualizarEstoque(@PathVariable UUID id, @Valid @RequestBody AtualizarEstoqueRequest request) {
        return medicamentoService.atualizarEstoque(currentUserProvider.getCurrentUser(), id, request);
    }
}
