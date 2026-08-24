package com.stepcare.core.convitecuidador.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CriarConviteRequest(@NotBlank @Email String email) {
}
