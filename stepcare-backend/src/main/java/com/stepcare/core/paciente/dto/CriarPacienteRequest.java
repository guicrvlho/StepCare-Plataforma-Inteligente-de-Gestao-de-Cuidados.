package com.stepcare.core.paciente.dto;

import com.stepcare.core.paciente.ModuloAtivo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

import java.time.LocalDate;

public record CriarPacienteRequest(
        @NotBlank String nome,
        @NotNull @Past LocalDate dataNascimento,
        ModuloAtivo moduloAtivo,
        String fotoUrl,
        String alergias,
        String fobias,
        String contatoEmergencia,
        String medicoResponsavel
) {
}
