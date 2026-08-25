package com.stepcare.core.familia.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Endpoint de bootstrap: cria a família e o usuário Responsável em uma única chamada, sem login prévio. */
public record CriarFamiliaRequest(
        @NotBlank String familiaNome,
        @NotBlank String responsavelNome,
        @NotBlank @Email String responsavelEmail,
        String responsavelTelefone,
        @NotBlank @Size(min = 6, message = "A senha deve ter pelo menos 6 caracteres") String senha
) {
}
