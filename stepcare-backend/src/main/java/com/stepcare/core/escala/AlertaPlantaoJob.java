package com.stepcare.core.escala;

import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.turno.TurnoRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Avisa a família quando o cuidador escalado não abriu o turno até {@link #TOLERANCIA} depois do
 * início previsto. Considera "iniciado" qualquer turno do mesmo cuidador com o mesmo paciente aberto
 * a partir de 1h antes do horário agendado (o cuidador pode chegar adiantado).
 */
@Component
public class AlertaPlantaoJob {

    static final Duration TOLERANCIA = Duration.ofMinutes(15);
    private static final Duration JANELA_MAXIMA = Duration.ofHours(6);
    private static final Duration ANTECEDENCIA_ACEITA = Duration.ofHours(1);
    private static final DateTimeFormatter HORA =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("America/Sao_Paulo"));

    private final EscalaTurnoRepository escalaTurnoRepository;
    private final TurnoRepository turnoRepository;
    private final NotificacaoService notificacaoService;

    public AlertaPlantaoJob(EscalaTurnoRepository escalaTurnoRepository, TurnoRepository turnoRepository,
                            NotificacaoService notificacaoService) {
        this.escalaTurnoRepository = escalaTurnoRepository;
        this.turnoRepository = turnoRepository;
        this.notificacaoService = notificacaoService;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    @Transactional
    public void verificar() {
        verificar(Instant.now());
    }

    /** Separado do agendamento para poder ser testado com um "agora" fixo. */
    @Transactional
    public int verificar(Instant agora) {
        int alertas = 0;
        for (EscalaTurno escala : escalaTurnoRepository
                .findByAlertaNaoIniciadoEmIsNullAndInicioBetween(agora.minus(JANELA_MAXIMA), agora.minus(TOLERANCIA))) {
            boolean iniciado = turnoRepository.existsByCuidadorIdAndPacienteIdAndInicioAfter(
                    escala.getCuidador().getId(), escala.getPaciente().getId(), escala.getInicio().minus(ANTECEDENCIA_ACEITA));
            if (iniciado) {
                continue;
            }
            notificacaoService.notificarResponsaveis(escala.getFamilia().getId(), TipoNotificacao.TURNO_NAO_INICIADO,
                    "Plantão não iniciado: " + escala.getCuidador().getNome(),
                    escala.getCuidador().getNome() + " deveria ter começado às " + HORA.format(escala.getInicio())
                            + " com " + escala.getPaciente().getNome() + " e ainda não abriu o turno.",
                    "ESCALA:" + escala.getId());
            escala.setAlertaNaoIniciadoEm(agora);
            alertas++;
        }
        return alertas;
    }
}
