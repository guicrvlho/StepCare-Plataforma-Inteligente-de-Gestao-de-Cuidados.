package com.stepcare.core.sinalvital;

/**
 * Tipos de sinal vital com unidade e faixa de referência para adulto/idoso. As faixas servem só para
 * avisar a família de um valor a conferir; não são diagnóstico (o app não interpreta clinicamente).
 */
public enum TipoSinalVital {
    PRESSAO_ARTERIAL("Pressão arterial", "mmHg"),
    GLICEMIA("Glicemia", "mg/dL"),
    TEMPERATURA("Temperatura", "°C"),
    SATURACAO("Saturação", "%"),
    FREQUENCIA_CARDIACA("Frequência cardíaca", "bpm"),
    PESO("Peso", "kg");

    private final String rotulo;
    private final String unidade;

    TipoSinalVital(String rotulo, String unidade) {
        this.rotulo = rotulo;
        this.unidade = unidade;
    }

    public String rotulo() {
        return rotulo;
    }

    public String unidade() {
        return unidade;
    }

    /** valor2 é a diastólica na pressão arterial; ignorado nos demais tipos. */
    public boolean foraDaFaixa(double valor, Double valor2) {
        return switch (this) {
            case PRESSAO_ARTERIAL -> valor >= 140 || valor < 90 || (valor2 != null && (valor2 >= 90 || valor2 < 60));
            case GLICEMIA -> valor < 70 || valor > 180;
            case TEMPERATURA -> valor >= 37.8 || valor < 35;
            case SATURACAO -> valor < 92;
            case FREQUENCIA_CARDIACA -> valor < 50 || valor > 110;
            case PESO -> false;
        };
    }

    public String formatar(double valor, Double valor2) {
        String numero = valor == Math.floor(valor) ? String.valueOf((long) valor) : String.valueOf(valor);
        if (this == PRESSAO_ARTERIAL && valor2 != null) {
            String diastolica = valor2 == Math.floor(valor2) ? String.valueOf(valor2.longValue()) : String.valueOf(valor2);
            numero = numero + "/" + diastolica;
        }
        return numero + " " + unidade;
    }
}
