package com.stepcare.core.checklist;

import com.stepcare.common.security.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ChecklistController {

    private final ChecklistService checklistService;
    private final CurrentUserProvider currentUserProvider;

    public ChecklistController(ChecklistService checklistService, CurrentUserProvider currentUserProvider) {
        this.checklistService = checklistService;
        this.currentUserProvider = currentUserProvider;
    }

    public record NovoItemRequest(String descricao) {
    }

    public record MarcarRequest(boolean feito) {
    }

    @GetMapping("/api/pacientes/{pacienteId}/checklist")
    public List<ChecklistService.ItemResponse> listarItens(@PathVariable UUID pacienteId) {
        return checklistService.listarItens(currentUserProvider.getCurrentUser(), pacienteId);
    }

    @PostMapping("/api/pacientes/{pacienteId}/checklist")
    @ResponseStatus(HttpStatus.CREATED)
    public ChecklistService.ItemResponse criarItem(@PathVariable UUID pacienteId, @RequestBody NovoItemRequest request) {
        return checklistService.criarItem(currentUserProvider.getCurrentUser(), pacienteId, request.descricao());
    }

    @DeleteMapping("/api/checklist/itens/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removerItem(@PathVariable UUID itemId) {
        checklistService.removerItem(currentUserProvider.getCurrentUser(), itemId);
    }

    @GetMapping("/api/turnos/{turnoId}/checklist")
    public List<ChecklistService.ItemDoTurnoResponse> checklistDoTurno(@PathVariable UUID turnoId) {
        return checklistService.checklistDoTurno(currentUserProvider.getCurrentUser(), turnoId);
    }

    @PutMapping("/api/turnos/{turnoId}/checklist/{itemId}")
    public List<ChecklistService.ItemDoTurnoResponse> marcar(@PathVariable UUID turnoId, @PathVariable UUID itemId,
                                                             @RequestBody MarcarRequest request) {
        return checklistService.marcar(currentUserProvider.getCurrentUser(), turnoId, itemId, request.feito());
    }
}
