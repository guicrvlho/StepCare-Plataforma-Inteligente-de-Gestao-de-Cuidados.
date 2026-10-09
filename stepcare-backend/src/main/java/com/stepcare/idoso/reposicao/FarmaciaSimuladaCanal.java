package com.stepcare.idoso.reposicao;

import com.stepcare.idoso.medicamento.Medicamento;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** Simula o envio do pedido: gera um protocolo local e um link de busca do medicamento. */
@Component
public class FarmaciaSimuladaCanal implements FarmaciaCanal {

    private static final List<String> PARCEIRAS = List.of("Farmácia São Paulo", "Droga Popular", "FarmaVida");

    @Override
    public List<String> farmaciasParceiras() {
        return PARCEIRAS;
    }

    @Override
    public Envio solicitar(String farmacia, Medicamento medicamento, int quantidade) {
        String protocolo = "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String busca = URLEncoder.encode(medicamento.getNome() + " " + medicamento.getDosagem() + " " + farmacia,
                StandardCharsets.UTF_8);
        return new Envio(protocolo, "https://www.google.com/search?tbm=shop&q=" + busca);
    }
}
