package com.stepcare.core.cuidadorpaciente.dto;

import com.stepcare.core.cuidadorpaciente.CuidadorPaciente;

import java.time.LocalDate;
import java.util.UUID;

public record CuidadorPacienteResponse(
        UUID id,
        UUID cuidadorId,
        String cuidadorNome,
        UUID pacienteId,
        LocalDate dataInicio,
        LocalDate dataFim,
        boolean ativo
) {

    public static CuidadorPacienteResponse from(CuidadorPaciente vinculo) {
        return new CuidadorPacienteResponse(
                vinculo.getId(),
                vinculo.getCuidador().getId(),
                vinculo.getCuidador().getNome(),
                vinculo.getPaciente().getId(),
                vinculo.getDataInicio(),
                vinculo.getDataFim(),
                vinculo.isAtivo());
    }
}
