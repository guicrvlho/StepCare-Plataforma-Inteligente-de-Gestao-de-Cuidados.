package com.stepcare.core.ocorrencia.dto;

import com.stepcare.core.ocorrencia.GravidadeOcorrencia;
import com.stepcare.core.ocorrencia.TipoOcorrencia;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CriarOcorrenciaRequest(
        @NotNull UUID pacienteId,
        /** Opcional: o Cuidador registra dentro do turno; Responsável e autocuidado registram sem turno. */
        UUID turnoId,
        @NotNull TipoOcorrencia tipo,
        String descricao,
        @NotNull GravidadeOcorrencia gravidade,
        Double posicaoX,
        Double posicaoY
) {
}
