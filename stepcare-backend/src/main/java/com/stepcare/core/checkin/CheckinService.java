package com.stepcare.core.checkin;

import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.paciente.PacienteRepository;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Check-in diário: a partir do horário configurado o paciente (ou quem estiver com ele) confirma
 * "estou bem". Sem resposta até horário + tolerância, a família recebe CHECKIN_PERDIDO uma vez no dia.
 */
@Service
public class CheckinService {

    static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");

    private final CheckinDiarioRepository checkinRepository;
    private final PacienteRepository pacienteRepository;
    private final PacienteAccessService pacienteAccessService;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoService notificacaoService;

    public CheckinService(CheckinDiarioRepository checkinRepository, PacienteRepository pacienteRepository,
                          PacienteAccessService pacienteAccessService, UsuarioRepository usuarioRepository,
                          NotificacaoService notificacaoService) {
        this.checkinRepository = checkinRepository;
        this.pacienteRepository = pacienteRepository;
        this.pacienteAccessService = pacienteAccessService;
        this.usuarioRepository = usuarioRepository;
        this.notificacaoService = notificacaoService;
    }

    public record ConfigRequest(boolean ativo, LocalTime horario, Integer toleranciaMin) {
    }

    /** pendente = já passou do horário de hoje e ainda não houve resposta. */
    public record StatusResponse(boolean ativo, LocalTime horario, int toleranciaMin, boolean respondidoHoje,
                                 Instant respondidoEm, boolean pendente) {
    }

    @Transactional
    public StatusResponse configurar(AuthenticatedUser usuarioAtual, UUID pacienteId, ConfigRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável configura o check-in",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        if (request.ativo() && request.horario() == null) {
            throw new IllegalArgumentException("Escolha o horário do check-in");
        }
        paciente.setCheckinAtivo(request.ativo());
        paciente.setCheckinHorario(request.horario());
        if (request.toleranciaMin() != null) {
            paciente.setCheckinToleranciaMin(Math.min(Math.max(request.toleranciaMin(), 15), 720));
        }
        return status(paciente, Instant.now());
    }

    @Transactional(readOnly = true)
    public StatusResponse consultar(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        return status(pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId), Instant.now());
    }

    @Transactional
    public StatusResponse responder(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        Instant agora = Instant.now();
        CheckinDiario checkin = registroDoDia(paciente, LocalDate.ofInstant(agora, ZONA));
        if (checkin.getRespondidoEm() == null) {
            checkin.setRespondidoEm(agora);
            checkin.setRespondidoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
            checkinRepository.save(checkin);
        }
        return status(paciente, agora);
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 45_000)
    @Transactional
    public void verificar() {
        verificar(Instant.now());
    }

    @Transactional
    public int verificar(Instant agora) {
        ZonedDateTime local = agora.atZone(ZONA);
        int alertas = 0;
        for (Paciente paciente : pacienteRepository.findByCheckinAtivoTrueAndAtivoTrue()) {
            if (paciente.getCheckinHorario() == null) {
                continue;
            }
            LocalTime limite = paciente.getCheckinHorario().plusMinutes(paciente.getCheckinToleranciaMin());
            boolean passouDoLimite = limite.isAfter(paciente.getCheckinHorario())
                    ? local.toLocalTime().isAfter(limite)
                    : false; // tolerância que atravessa a meia-noite: não alerta no mesmo dia
            if (!passouDoLimite) {
                continue;
            }
            CheckinDiario checkin = registroDoDia(paciente, local.toLocalDate());
            if (checkin.getRespondidoEm() != null || checkin.getAlertaEnviadoEm() != null) {
                continue;
            }
            notificacaoService.notificarResponsaveis(paciente.getFamilia().getId(), TipoNotificacao.CHECKIN_PERDIDO,
                    "Check-in sem resposta: " + paciente.getNome(),
                    paciente.getNome() + " não confirmou que está bem desde as " + paciente.getCheckinHorario()
                            + ". Tente ligar.",
                    "PACIENTE:" + paciente.getId());
            checkin.setAlertaEnviadoEm(agora);
            checkinRepository.save(checkin);
            alertas++;
        }
        return alertas;
    }

    private CheckinDiario registroDoDia(Paciente paciente, LocalDate dia) {
        return checkinRepository.findByPacienteIdAndData(paciente.getId(), dia).orElseGet(() -> {
            CheckinDiario novo = new CheckinDiario();
            novo.setPaciente(paciente);
            novo.setData(dia);
            return novo;
        });
    }

    private StatusResponse status(Paciente paciente, Instant agora) {
        ZonedDateTime local = agora.atZone(ZONA);
        var hoje = checkinRepository.findByPacienteIdAndData(paciente.getId(), local.toLocalDate());
        Instant respondidoEm = hoje.map(CheckinDiario::getRespondidoEm).orElse(null);
        boolean pendente = paciente.isCheckinAtivo() && paciente.getCheckinHorario() != null
                && !local.toLocalTime().isBefore(paciente.getCheckinHorario()) && respondidoEm == null;
        return new StatusResponse(paciente.isCheckinAtivo(), paciente.getCheckinHorario(),
                paciente.getCheckinToleranciaMin(), respondidoEm != null, respondidoEm, pendente);
    }
}
