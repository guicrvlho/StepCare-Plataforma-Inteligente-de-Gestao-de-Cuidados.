package com.stepcare.core.marcacaocorporal.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;

public record CriarMarcacaoCorporalRequest(
        @NotBlank String descricao,
        @NotNull Double posicaoX,
        @NotNull Double posicaoY
) {
}
