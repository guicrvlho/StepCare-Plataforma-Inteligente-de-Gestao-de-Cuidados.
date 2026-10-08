package com.stepcare.core.notificacao;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.notificacao.dto.EnvioResponse;
import com.stepcare.core.notificacao.dto.NotificacaoResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Feed do Responsável no MVP: o cliente faz polling aqui, enviando "since" com o criadoEm da última notificação recebida. */
@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;
    private final CurrentUserProvider currentUserProvider;

    public NotificacaoController(NotificacaoService notificacaoService, CurrentUserProvider currentUserProvider) {
        this.notificacaoService = notificacaoService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    public List<NotificacaoResponse> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since) {
        return notificacaoService.listar(currentUserProvider.getCurrentUser(), since);
    }

    @GetMapping("/envios")
    public List<EnvioResponse> listarEnvios() {
        return notificacaoService.listarEnvios(currentUserProvider.getCurrentUser());
    }

    @PutMapping("/{id}/lida")
    public void marcarComoLida(@PathVariable UUID id) {
        notificacaoService.marcarComoLida(currentUserProvider.getCurrentUser(), id);
    }
}
