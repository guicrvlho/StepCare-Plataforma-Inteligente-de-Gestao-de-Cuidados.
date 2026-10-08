package com.stepcare.core.notificacao.dto;

import com.stepcare.core.notificacao.canal.NotificacaoEnvio;

import java.time.Instant;
import java.util.UUID;

public record EnvioResponse(UUID id, String canal, String destino, String status, String mensagem, Instant criadoEm) {

    public static EnvioResponse from(NotificacaoEnvio envio) {
        return new EnvioResponse(envio.getId(), envio.getCanal().name(), envio.getDestino(),
                envio.getStatus().name(), envio.getMensagem(), envio.getCriadoEm());
    }
}
