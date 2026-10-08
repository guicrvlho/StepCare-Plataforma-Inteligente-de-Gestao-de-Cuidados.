package com.stepcare.idoso.doseregistro.dto;

import com.stepcare.idoso.doseregistro.DoseRegistro;
import com.stepcare.idoso.doseregistro.StatusDose;

import java.time.Instant;
import java.util.UUID;

/** Não expõe fotoUrl — a foto é servida por GET /api/doses/{id}/foto, autorizado. */
public record DoseResponse(
        UUID id,
        UUID medicamentoId,
        String medicamentoNome,
        UUID turnoId,
        Instant horarioPrevisto,
        Instant horarioAplicado,
        boolean temFoto,
        UUID confirmadoPorId,
        String confirmadoPorNome,
        StatusDose status
) {

    public static DoseResponse from(DoseRegistro dose) {
        return new DoseResponse(
                dose.getId(),
                dose.getMedicamento().getId(),
                dose.getMedicamento().getNome(),
                dose.getTurno() != null ? dose.getTurno().getId() : null,
                dose.getHorarioPrevisto(),
                dose.getHorarioAplicado(),
                dose.getFotoUrl() != null,
                dose.getConfirmadoPor().getId(),
                dose.getConfirmadoPor().getNome(),
                dose.getStatus());
    }
}
