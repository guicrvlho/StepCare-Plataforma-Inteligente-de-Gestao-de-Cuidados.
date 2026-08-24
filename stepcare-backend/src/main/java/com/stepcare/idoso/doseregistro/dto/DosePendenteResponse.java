package com.stepcare.idoso.doseregistro.dto;

import java.time.Instant;
import java.util.UUID;

/** Horário previsto (a partir de medicamento.horarios) de hoje que ainda não tem nenhum DoseRegistro. */
public record DosePendenteResponse(
        UUID medicamentoId,
        String medicamentoNome,
        boolean exigeFoto,
        Instant horarioPrevisto,
        boolean atrasada
) {
}
