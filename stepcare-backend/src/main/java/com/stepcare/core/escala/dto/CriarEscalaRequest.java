package com.stepcare.core.escala.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

/**
 * @param repetirSemanas quantas semanas adicionais replicar este turno (0 = só o turno informado;
 *                       3 = cria também nas 3 semanas seguintes, no mesmo dia e horário).
 */
public record CriarEscalaRequest(
        @NotNull UUID cuidadorId,
        @NotNull UUID pacienteId,
        @NotNull Instant inicio,
        @NotNull Instant fim,
        String observacao,
        Integer repetirSemanas
) {
}
