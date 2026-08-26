package com.stepcare.idoso.medicamento.dto;

import com.stepcare.idoso.medicamento.CategoriaMedicamento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.util.List;

/** Cria o medicamento e o estoque inicial em uma única chamada, já que a relação é 1:1. */
public record CriarMedicamentoRequest(
        @NotBlank String nome,
        @NotBlank String dosagem,
        String via,
        @NotNull CategoriaMedicamento categoria,
        @NotEmpty List<LocalTime> horarios,
        boolean exigeFoto,
        @NotNull @Min(0) Integer quantidadeInicial,
        @NotNull @Min(0) Integer quantidadeMinimaAlerta,
        @NotBlank String unidade
) {
}
