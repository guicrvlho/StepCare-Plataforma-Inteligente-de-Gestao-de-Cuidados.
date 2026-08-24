package com.stepcare.core.notificacao.dto;

import com.stepcare.core.notificacao.Notificacao;
import com.stepcare.core.notificacao.TipoNotificacao;

import java.time.Instant;
import java.util.UUID;

public record NotificacaoResponse(
        UUID id,
        TipoNotificacao tipo,
        String titulo,
        String corpo,
        boolean lida,
        String referenciaEntidade,
        Instant criadoEm
) {

    public static NotificacaoResponse from(Notificacao notificacao) {
        return new NotificacaoResponse(
                notificacao.getId(),
                notificacao.getTipo(),
                notificacao.getTitulo(),
                notificacao.getCorpo(),
                notificacao.isLida(),
                notificacao.getReferenciaEntidade(),
                notificacao.getCriadoEm());
    }
}
