package com.stepcare.idoso.reposicao;

import com.stepcare.idoso.medicamento.Medicamento;

import java.util.List;

/**
 * Ponto de integração com farmácias. A implementação atual é simulada; uma API real de
 * parceiro (pedido, status de entrega) entra como outra implementação desta interface.
 */
public interface FarmaciaCanal {

    record Envio(String protocolo, String linkCompra) {
    }

    List<String> farmaciasParceiras();

    Envio solicitar(String farmacia, Medicamento medicamento, int quantidade);
}
