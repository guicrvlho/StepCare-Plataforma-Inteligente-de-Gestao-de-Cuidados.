package com.stepcare.idoso.doseregistro.dto;

import com.stepcare.idoso.doseregistro.StatusDose;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record CriarDoseRequest(
        @NotNull UUID medicamentoId,
        /** Obrigatório para o Cuidador; paciente em autocuidado e Responsável confirmam sem turno. */
        UUID turnoId,
        @NotNull Instant horarioPrevisto,
        @NotNull StatusDose status
) {
}
