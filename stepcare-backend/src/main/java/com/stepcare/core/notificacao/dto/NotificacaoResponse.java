package com.stepcare.core.notificacao.dto;

import com.stepcare.core.notificacao.Notificacao;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.notificacao.canal.NotificacaoEnvio;

import java.time.Instant;
import java.util.UUID;

/** whatsapp: status do envio pelo WhatsApp (SIMULADO/ENVIADO/FALHOU) ou null se não houve envio. */
public record NotificacaoResponse(
        UUID id,
        TipoNotificacao tipo,
        String titulo,
        String corpo,
        boolean lida,
        String referenciaEntidade,
        Instant criadoEm,
        String whatsapp
) {

    public static NotificacaoResponse from(Notificacao notificacao, NotificacaoEnvio envio) {
        return new NotificacaoResponse(
                notificacao.getId(),
                notificacao.getTipo(),
                notificacao.getTitulo(),
                notificacao.getCorpo(),
                notificacao.isLida(),
                notificacao.getReferenciaEntidade(),
                notificacao.getCriadoEm(),
                envio != null ? envio.getStatus().name() : null);
    }
}
