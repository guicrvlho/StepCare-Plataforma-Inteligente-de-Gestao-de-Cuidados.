package com.stepcare.idoso.doseregistro.dto;

import com.stepcare.idoso.doseregistro.StatusDose;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record CriarDoseRequest(
        @NotNull UUID medicamentoId,
        @NotNull UUID turnoId,
        @NotNull Instant horarioPrevisto,
        @NotNull StatusDose status
) {
}
