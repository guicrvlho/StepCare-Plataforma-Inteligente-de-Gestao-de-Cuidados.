package com.stepcare.idoso.medicamento.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AtualizarEstoqueRequest(@NotNull @Min(0) Integer quantidadeAtual, @NotNull @Min(0) Integer quantidadeMinimaAlerta) {
}
