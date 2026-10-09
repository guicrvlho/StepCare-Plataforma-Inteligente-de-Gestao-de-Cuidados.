package com.stepcare.idoso.reposicao;

import com.stepcare.common.security.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ReposicaoController {

    private final ReposicaoService service;
    private final CurrentUserProvider currentUserProvider;

    public ReposicaoController(ReposicaoService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/farmacias")
    public List<String> farmacias() {
        return service.farmacias();
    }

    @PostMapping("/medicamentos/{medicamentoId}/reposicao")
    @ResponseStatus(HttpStatus.CREATED)
    public ReposicaoService.PedidoResponse solicitar(@PathVariable UUID medicamentoId,
                                                     @RequestBody(required = false) ReposicaoService.SolicitarRequest request) {
        return service.solicitar(currentUserProvider.getCurrentUser(), medicamentoId, request);
    }

    @GetMapping("/pacientes/{pacienteId}/reposicoes")
    public List<ReposicaoService.PedidoResponse> listar(@PathVariable UUID pacienteId) {
        return service.listar(currentUserProvider.getCurrentUser(), pacienteId);
    }

    @PostMapping("/reposicoes/{pedidoId}/recebido")
    public ReposicaoService.PedidoResponse receber(@PathVariable UUID pedidoId) {
        return service.receber(currentUserProvider.getCurrentUser(), pedidoId);
    }

    @PostMapping("/reposicoes/{pedidoId}/cancelar")
    public ReposicaoService.PedidoResponse cancelar(@PathVariable UUID pedidoId) {
        return service.cancelar(currentUserProvider.getCurrentUser(), pedidoId);
    }
}
