package com.stepcare.core.paciente.dto;

import com.stepcare.core.paciente.ModuloAtivo;
import com.stepcare.core.paciente.Paciente;

import java.time.LocalDate;
import java.util.UUID;

public record PacienteResponse(
        UUID id,
        UUID familiaId,
        String nome,
        LocalDate dataNascimento,
        ModuloAtivo moduloAtivo,
        String fotoUrl,
        String alergias,
        String fobias,
        String contatoEmergencia,
        String medicoResponsavel,
        /** E-mail do login próprio do paciente, ou null se ele ainda não tem acesso. */
        String acessoEmail
) {

    public static PacienteResponse from(Paciente paciente) {
        return new PacienteResponse(
                paciente.getId(),
                paciente.getFamilia().getId(),
                paciente.getNome(),
                paciente.getDataNascimento(),
                paciente.getModuloAtivo(),
                paciente.getFotoUrl(),
                paciente.getAlergias(),
                paciente.getFobias(),
                paciente.getContatoEmergencia(),
                paciente.getMedicoResponsavel(),
                paciente.getUsuario() != null ? paciente.getUsuario().getEmail() : null);
    }
}
