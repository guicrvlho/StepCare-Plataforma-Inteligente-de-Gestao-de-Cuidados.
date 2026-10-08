package com.stepcare.core.turno.dto;

import com.stepcare.core.turno.StatusTurno;
import com.stepcare.core.turno.Turno;

import java.time.Instant;
import java.util.UUID;

public record TurnoResponse(
        UUID id,
        UUID cuidadorId,
        String cuidadorNome,
        UUID pacienteId,
        Instant inicio,
        Instant fim,
        StatusTurno status,
        String resumoAbertura,
        String resumoFechamento,
        String passagemFeito,
        String passagemPendencias,
        String passagemRecado
) {

    public static TurnoResponse from(Turno turno) {
        return new TurnoResponse(
                turno.getId(),
                turno.getCuidador().getId(),
                turno.getCuidador().getNome(),
                turno.getPaciente().getId(),
                turno.getInicio(),
                turno.getFim(),
                turno.getStatus(),
                turno.getResumoAbertura(),
                turno.getResumoFechamento(),
                turno.getPassagemFeito(),
                turno.getPassagemPendencias(),
                turno.getPassagemRecado());
    }
}
