package com.stepcare.idoso.medicamento.dto;

import com.stepcare.idoso.medicamento.CategoriaMedicamento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.util.List;

public record AtualizarMedicamentoRequest(
        @NotBlank String nome,
        @NotBlank String dosagem,
        String via,
        @NotNull CategoriaMedicamento categoria,
        @NotEmpty List<LocalTime> horarios,
        boolean exigeFoto
) {
}
