package com.stepcare.core.ocorrencia.dto;

import com.stepcare.core.ocorrencia.GravidadeOcorrencia;
import com.stepcare.core.ocorrencia.Ocorrencia;
import com.stepcare.core.ocorrencia.TipoOcorrencia;

import java.time.Instant;
import java.util.UUID;

/** Não expõe fotoUrl (caminho interno em disco) — a foto é servida por GET /api/ocorrencias/{id}/foto, autorizado. */
public record OcorrenciaResponse(
        UUID id,
        UUID pacienteId,
        UUID turnoId,
        TipoOcorrencia tipo,
        String descricao,
        GravidadeOcorrencia gravidade,
        boolean temFoto,
        UUID registradoPorId,
        String registradoPorNome,
        Instant criadoEm,
        Double posicaoX,
        Double posicaoY
) {

    public static OcorrenciaResponse from(Ocorrencia ocorrencia) {
        return new OcorrenciaResponse(
                ocorrencia.getId(),
                ocorrencia.getPaciente().getId(),
                ocorrencia.getTurno() != null ? ocorrencia.getTurno().getId() : null,
                ocorrencia.getTipo(),
                ocorrencia.getDescricao(),
                ocorrencia.getGravidade(),
                ocorrencia.getFotoUrl() != null,
                ocorrencia.getRegistradoPor().getId(),
                ocorrencia.getRegistradoPor().getNome(),
                ocorrencia.getCriadoEm(),
                ocorrencia.getPosicaoX(),
                ocorrencia.getPosicaoY());
    }
}
