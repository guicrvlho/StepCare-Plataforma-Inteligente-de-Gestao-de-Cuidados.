package com.stepcare.core.checkin;

import com.stepcare.core.familia.Familia;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.paciente.PacienteRepository;
import com.stepcare.core.usuario.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckinServiceTest {

    @Mock
    private CheckinDiarioRepository checkinRepository;
    @Mock
    private PacienteRepository pacienteRepository;
    @Mock
    private PacienteAccessService pacienteAccessService;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private NotificacaoService notificacaoService;

    @InjectMocks
    private CheckinService service;

    /** 10:30 em São Paulo (UTC-3). */
    private final Instant dezEMeia = Instant.parse("2026-10-08T13:30:00Z");
    private final LocalDate hoje = LocalDate.of(2026, 10, 8);

    private Paciente pacienteComCheckinAs(LocalTime horario) {
        Familia familia = new Familia();
        familia.setId(UUID.randomUUID());
        Paciente paciente = new Paciente();
        paciente.setId(UUID.randomUUID());
        paciente.setNome("Dona Rosa");
        paciente.setFamilia(familia);
        paciente.setCheckinAtivo(true);
        paciente.setCheckinHorario(horario);
        paciente.setCheckinToleranciaMin(120);
        return paciente;
    }

    @Test
    void alertaQuandoNaoRespondeuAteHorarioMaisTolerancia() {
        Paciente paciente = pacienteComCheckinAs(LocalTime.of(8, 0));
        when(pacienteRepository.findByCheckinAtivoTrueAndAtivoTrue()).thenReturn(List.of(paciente));
        when(checkinRepository.findByPacienteIdAndData(paciente.getId(), hoje)).thenReturn(Optional.empty());

        int alertas = service.verificar(dezEMeia);

        assertThat(alertas).isEqualTo(1);
        verify(notificacaoService).notificarResponsaveis(eq(paciente.getFamilia().getId()),
                eq(TipoNotificacao.CHECKIN_PERDIDO), anyString(), anyString(), anyString());
    }

    @Test
    void naoAlertaDentroDaTolerancia() {
        Paciente paciente = pacienteComCheckinAs(LocalTime.of(9, 0));
        when(pacienteRepository.findByCheckinAtivoTrueAndAtivoTrue()).thenReturn(List.of(paciente));

        assertThat(service.verificar(dezEMeia)).isZero();
        verify(notificacaoService, never()).notificarResponsaveis(any(), any(), any(), any(), any());
    }

    @Test
    void naoAlertaQuemJaRespondeu() {
        Paciente paciente = pacienteComCheckinAs(LocalTime.of(8, 0));
        CheckinDiario respondido = new CheckinDiario();
        respondido.setRespondidoEm(Instant.parse("2026-10-08T11:05:00Z"));
        when(pacienteRepository.findByCheckinAtivoTrueAndAtivoTrue()).thenReturn(List.of(paciente));
        when(checkinRepository.findByPacienteIdAndData(paciente.getId(), hoje)).thenReturn(Optional.of(respondido));

        assertThat(service.verificar(dezEMeia)).isZero();
        verify(notificacaoService, never()).notificarResponsaveis(any(), any(), any(), any(), any());
    }
}
