package com.stepcare.idoso.medicamento.dto;

import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamento;
import com.stepcare.idoso.medicamento.CategoriaMedicamento;
import com.stepcare.idoso.medicamento.Medicamento;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record MedicamentoResponse(
        UUID id,
        UUID pacienteId,
        String nome,
        String dosagem,
        String via,
        CategoriaMedicamento categoria,
        List<LocalTime> horarios,
        boolean exigeFoto,
        boolean ativo,
        EstoqueResponse estoque
) {

    public static MedicamentoResponse from(Medicamento medicamento, EstoqueMedicamento estoque) {
        return new MedicamentoResponse(
                medicamento.getId(),
                medicamento.getPaciente().getId(),
                medicamento.getNome(),
                medicamento.getDosagem(),
                medicamento.getVia(),
                medicamento.getCategoria(),
                List.copyOf(medicamento.getHorarios()),
                medicamento.isExigeFoto(),
                medicamento.isAtivo(),
                EstoqueResponse.from(estoque));
    }
}
