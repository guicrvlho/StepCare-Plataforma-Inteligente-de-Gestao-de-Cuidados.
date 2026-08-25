package com.stepcare.core.convitecuidador.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AceitarConviteRequest(
        @NotBlank String nome,
        @NotBlank @Size(min = 6, message = "A senha deve ter pelo menos 6 caracteres") String senha
) {
}
