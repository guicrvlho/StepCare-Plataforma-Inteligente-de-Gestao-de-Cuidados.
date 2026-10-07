package com.stepcare.core.escala.dto;

import com.stepcare.core.escala.EscalaTurno;

import java.time.Instant;
import java.util.UUID;

public record EscalaResponse(
        UUID id,
        UUID cuidadorId,
        String cuidadorNome,
        UUID pacienteId,
        String pacienteNome,
        Instant inicio,
        Instant fim,
        String observacao
) {

    public static EscalaResponse from(EscalaTurno escala) {
        return new EscalaResponse(
                escala.getId(),
                escala.getCuidador().getId(),
                escala.getCuidador().getNome(),
                escala.getPaciente().getId(),
                escala.getPaciente().getNome(),
                escala.getInicio(),
                escala.getFim(),
                escala.getObservacao());
    }
}
