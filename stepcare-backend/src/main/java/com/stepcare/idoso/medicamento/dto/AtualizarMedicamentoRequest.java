package com.stepcare.idoso.medicamento.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.time.LocalTime;
import java.util.List;

public record AtualizarMedicamentoRequest(
        @NotBlank String nome,
        @NotBlank String dosagem,
        String via,
        @NotEmpty List<LocalTime> horarios,
        boolean exigeFoto
) {
}
