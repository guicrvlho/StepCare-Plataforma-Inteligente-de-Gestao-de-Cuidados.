package com.stepcare.core.familia.dto;

import com.stepcare.core.paciente.ModuloAtivo;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Autocuidado: a própria pessoa cria a conta e passa a gerenciar o próprio cuidado.
 * Cria, em uma única chamada: a família, o usuário (como Responsável de si mesmo) e o
 * registro de Paciente que representa essa pessoa.
 */
public record AutocuidadoRequest(
        @NotBlank String nome,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, message = "A senha deve ter pelo menos 6 caracteres") String senha,
        String telefone,
        @NotNull @Past LocalDate dataNascimento,
        ModuloAtivo moduloAtivo
) {
}
