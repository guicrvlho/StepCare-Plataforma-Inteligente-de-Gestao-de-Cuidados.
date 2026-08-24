package com.stepcare.core.convitecuidador.dto;

import jakarta.validation.constraints.NotBlank;

public record AceitarConviteRequest(@NotBlank String nome) {
}
