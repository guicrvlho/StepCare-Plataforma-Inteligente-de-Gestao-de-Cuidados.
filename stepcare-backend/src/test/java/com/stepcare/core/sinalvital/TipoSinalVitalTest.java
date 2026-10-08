package com.stepcare.core.sinalvital;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TipoSinalVitalTest {

    @Test
    void pressaoForaDaFaixaPelaMaximaOuPelaMinima() {
        assertThat(TipoSinalVital.PRESSAO_ARTERIAL.foraDaFaixa(120, 80.0)).isFalse();
        assertThat(TipoSinalVital.PRESSAO_ARTERIAL.foraDaFaixa(150, 80.0)).isTrue();
        assertThat(TipoSinalVital.PRESSAO_ARTERIAL.foraDaFaixa(120, 95.0)).isTrue();
        assertThat(TipoSinalVital.PRESSAO_ARTERIAL.foraDaFaixa(85, 55.0)).isTrue();
    }

    @Test
    void faixasDosDemaisSinais() {
        assertThat(TipoSinalVital.GLICEMIA.foraDaFaixa(65, null)).isTrue();
        assertThat(TipoSinalVital.GLICEMIA.foraDaFaixa(110, null)).isFalse();
        assertThat(TipoSinalVital.TEMPERATURA.foraDaFaixa(37.8, null)).isTrue();
        assertThat(TipoSinalVital.TEMPERATURA.foraDaFaixa(36.5, null)).isFalse();
        assertThat(TipoSinalVital.SATURACAO.foraDaFaixa(91, null)).isTrue();
        assertThat(TipoSinalVital.FREQUENCIA_CARDIACA.foraDaFaixa(120, null)).isTrue();
        assertThat(TipoSinalVital.PESO.foraDaFaixa(150, null)).isFalse();
    }

    @Test
    void formataComUnidadeEPressaoComBarra() {
        assertThat(TipoSinalVital.PRESSAO_ARTERIAL.formatar(120, 80.0)).isEqualTo("120/80 mmHg");
        assertThat(TipoSinalVital.TEMPERATURA.formatar(37.5, null)).isEqualTo("37.5 °C");
        assertThat(TipoSinalVital.GLICEMIA.formatar(98, null)).isEqualTo("98 mg/dL");
    }
}
