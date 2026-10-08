package com.stepcare.core.turno.dto;

/**
 * Fechamento do turno com passagem de plantão. Todos opcionais para não travar quem fecha às pressas,
 * mas o app do cuidador pede ao menos "o que foi feito".
 */
public record FecharTurnoRequest(String resumoFechamento, String feito, String pendencias, String recado) {

    public FecharTurnoRequest(String resumoFechamento) {
        this(resumoFechamento, null, null, null);
    }
}
