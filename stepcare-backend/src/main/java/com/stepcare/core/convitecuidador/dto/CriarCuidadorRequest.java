package com.stepcare.core.convitecuidador.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Cadastro completo de um cuidador feito diretamente pelo Responsável (sem fluxo de convite).
 * A senha é definida na hora; o cuidador já consegue entrar com e-mail + senha.
 */
public record CriarCuidadorRequest(
        @NotBlank String nome,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, message = "A senha deve ter pelo menos 6 caracteres") String senha,
        String telefone,
        List<UUID> pacienteIds
) {
}
