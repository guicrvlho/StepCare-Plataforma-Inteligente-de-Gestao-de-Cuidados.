package com.stepcare.core.escala;

import com.stepcare.core.familia.Familia;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.turno.TurnoRepository;
import com.stepcare.core.usuario.Usuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertaPlantaoJobTest {

    @Mock
    private EscalaTurnoRepository escalaTurnoRepository;
    @Mock
    private TurnoRepository turnoRepository;
    @Mock
    private NotificacaoService notificacaoService;

    @InjectMocks
    private AlertaPlantaoJob job;

    private final Instant agora = Instant.parse("2026-10-08T11:00:00Z");

    private EscalaTurno escalaQueComecouHa(long minutos) {
        Familia familia = new Familia();
        familia.setId(UUID.randomUUID());
        Usuario cuidador = new Usuario();
        cuidador.setId(UUID.randomUUID());
        cuidador.setNome("Ana");
        Paciente paciente = new Paciente();
        paciente.setId(UUID.randomUUID());
        paciente.setNome("Maria");

        EscalaTurno escala = new EscalaTurno();
        escala.setId(UUID.randomUUID());
        escala.setFamilia(familia);
        escala.setCuidador(cuidador);
        escala.setPaciente(paciente);
        escala.setInicio(agora.minus(minutos, ChronoUnit.MINUTES));
        escala.setFim(agora.plus(6, ChronoUnit.HOURS));
        return escala;
    }

    @Test
    void alertaQuandoCuidadorNaoAbriuTurnoAposTolerancia() {
        EscalaTurno escala = escalaQueComecouHa(20);
        when(escalaTurnoRepository.findByAlertaNaoIniciadoEmIsNullAndInicioBetween(any(), any())).thenReturn(List.of(escala));
        when(turnoRepository.existsByCuidadorIdAndPacienteIdAndInicioAfter(any(), any(), any())).thenReturn(false);

        int alertas = job.verificar(agora);

        assertThat(alertas).isEqualTo(1);
        assertThat(escala.getAlertaNaoIniciadoEm()).isEqualTo(agora);
        verify(notificacaoService).notificarResponsaveis(eq(escala.getFamilia().getId()),
                eq(TipoNotificacao.TURNO_NAO_INICIADO), anyString(), anyString(), eq("ESCALA:" + escala.getId()));
    }

    @Test
    void naoAlertaQuandoTurnoFoiAberto() {
        EscalaTurno escala = escalaQueComecouHa(20);
        when(escalaTurnoRepository.findByAlertaNaoIniciadoEmIsNullAndInicioBetween(any(), any())).thenReturn(List.of(escala));
        when(turnoRepository.existsByCuidadorIdAndPacienteIdAndInicioAfter(any(), any(), any())).thenReturn(true);

        int alertas = job.verificar(agora);

        assertThat(alertas).isZero();
        assertThat(escala.getAlertaNaoIniciadoEm()).isNull();
        verify(notificacaoService, never()).notificarResponsaveis(any(), any(), any(), any(), any());
    }
}
