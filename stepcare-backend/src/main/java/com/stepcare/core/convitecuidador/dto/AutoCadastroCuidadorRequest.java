package com.stepcare.core.convitecuidador.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Auto-cadastro do cuidador (sem login prévio): cria a conta de cuidador sem família.
 * O vínculo a uma família/paciente é feito depois pelo Responsável.
 */
public record AutoCadastroCuidadorRequest(
        @NotBlank String nome,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, message = "A senha deve ter pelo menos 6 caracteres") String senha,
        String telefone
) {
}
