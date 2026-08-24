package com.stepcare.idoso.medicamento;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.idoso.medicamento.dto.CriarMedicamentoRequest;
import com.stepcare.idoso.medicamento.dto.MedicamentoResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pacientes/{pacienteId}/medicamentos")
public class PacienteMedicamentoController {

    private final MedicamentoService medicamentoService;
    private final CurrentUserProvider currentUserProvider;

    public PacienteMedicamentoController(MedicamentoService medicamentoService, CurrentUserProvider currentUserProvider) {
        this.medicamentoService = medicamentoService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public ResponseEntity<MedicamentoResponse> criar(@PathVariable UUID pacienteId,
                                                       @Valid @RequestBody CriarMedicamentoRequest request) {
        MedicamentoResponse response = medicamentoService.criar(currentUserProvider.getCurrentUser(), pacienteId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<MedicamentoResponse> listar(@PathVariable UUID pacienteId) {
        return medicamentoService.listar(currentUserProvider.getCurrentUser(), pacienteId);
    }
}
