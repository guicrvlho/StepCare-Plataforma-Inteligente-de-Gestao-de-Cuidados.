package com.stepcare.core.marcacaocorporal.dto;

import com.stepcare.core.marcacaocorporal.MarcacaoCorporal;

import java.time.Instant;
import java.util.UUID;

public record MarcacaoCorporalResponse(
        UUID id,
        UUID pacienteId,
        String descricao,
        Double posicaoX,
        Double posicaoY,
        String criadoPorNome,
        Instant criadoEm
) {

    public static MarcacaoCorporalResponse from(MarcacaoCorporal marcacao) {
        return new MarcacaoCorporalResponse(
                marcacao.getId(),
                marcacao.getPaciente().getId(),
                marcacao.getDescricao(),
                marcacao.getPosicaoX(),
                marcacao.getPosicaoY(),
                marcacao.getCriadoPor().getNome(),
                marcacao.getCriadoEm());
    }
}
