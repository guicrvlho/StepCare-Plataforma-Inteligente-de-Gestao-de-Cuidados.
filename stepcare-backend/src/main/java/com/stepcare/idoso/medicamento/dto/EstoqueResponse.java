package com.stepcare.idoso.medicamento.dto;

import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamento;

import java.util.UUID;

public record EstoqueResponse(UUID id, Integer quantidadeAtual, Integer quantidadeMinimaAlerta, String unidade, boolean estoqueBaixo) {

    public static EstoqueResponse from(EstoqueMedicamento estoque) {
        return new EstoqueResponse(
                estoque.getId(),
                estoque.getQuantidadeAtual(),
                estoque.getQuantidadeMinimaAlerta(),
                estoque.getUnidade(),
                estoque.getQuantidadeAtual() <= estoque.getQuantidadeMinimaAlerta());
    }
}
