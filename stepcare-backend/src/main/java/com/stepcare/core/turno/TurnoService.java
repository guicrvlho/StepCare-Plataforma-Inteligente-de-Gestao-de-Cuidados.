package com.stepcare.core.turno;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.checklist.ChecklistService;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.turno.dto.AbrirTurnoRequest;
import com.stepcare.core.turno.dto.FecharTurnoRequest;
import com.stepcare.core.turno.dto.TurnoResponse;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TurnoService {

    private final TurnoRepository turnoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteAccessService pacienteAccessService;
    private final NotificacaoService notificacaoService;
    private final ChecklistService checklistService;

    public TurnoService(TurnoRepository turnoRepository,
                         UsuarioRepository usuarioRepository,
                         PacienteAccessService pacienteAccessService,
                         NotificacaoService notificacaoService,
                         ChecklistService checklistService) {
        this.turnoRepository = turnoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteAccessService = pacienteAccessService;
        this.notificacaoService = notificacaoService;
        this.checklistService = checklistService;
    }

    @Transactional
    public TurnoResponse abrir(AuthenticatedUser usuarioAtual, AbrirTurnoRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Cuidador pode abrir um turno", RolePrincipal.CUIDADOR);
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, request.pacienteId());

        if (turnoRepository.findByPacienteIdAndStatus(paciente.getId(), StatusTurno.ABERTO).isPresent()) {
            throw new IllegalArgumentException("Já existe um turno aberto para este paciente");
        }

        Turno turno = new Turno();
        turno.setCuidador(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
        turno.setPaciente(paciente);
        turno.setInicio(Instant.now());
        turno.setStatus(StatusTurno.ABERTO);
        turno.setResumoAbertura(request.resumoAbertura());
        turno = turnoRepository.save(turno);

        notificacaoService.notificarResponsaveis(paciente.getFamilia().getId(), TipoNotificacao.TURNO_ABERTO,
                "Turno aberto", paciente.getNome() + ": turno iniciado", "TURNO:" + turno.getId());

        return TurnoResponse.from(turno);
    }

    @Transactional
    public TurnoResponse fechar(AuthenticatedUser usuarioAtual, UUID turnoId, FecharTurnoRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Cuidador pode fechar um turno", RolePrincipal.CUIDADOR);
        Turno turno = carregarComAcesso(usuarioAtual, turnoId);

        if (turno.getStatus() != StatusTurno.ABERTO) {
            throw new IllegalArgumentException("Turno já está fechado");
        }

        turno.setStatus(StatusTurno.FECHADO);
        turno.setFim(Instant.now());
        turno.setResumoFechamento(request.resumoFechamento());
        turno.setPassagemFeito(textoOuNulo(request.feito()));
        turno.setPassagemPendencias(textoOuNulo(request.pendencias()));
        turno.setPassagemRecado(textoOuNulo(request.recado()));

        StringBuilder corpo = new StringBuilder(turno.getPaciente().getNome() + ": turno encerrado por "
                + turno.getCuidador().getNome() + ".");
        String rotina = checklistService.resumoDoTurno(turno);
        if (rotina != null) {
            corpo.append(' ').append(rotina);
        }
        if (turno.getPassagemPendencias() != null) {
            corpo.append(" Pendências: ").append(turno.getPassagemPendencias());
        }
        notificacaoService.notificarResponsaveis(turno.getPaciente().getFamilia().getId(), TipoNotificacao.TURNO_FECHADO,
                "Turno fechado", corpo.toString(), "TURNO:" + turno.getId());

        return TurnoResponse.from(turno);
    }

    /** Última passagem de plantão do paciente, mostrada a quem vai abrir o próximo turno. */
    @Transactional(readOnly = true)
    public Optional<TurnoResponse> ultimaPassagem(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return turnoRepository.findFirstByPacienteIdAndStatusOrderByFimDesc(pacienteId, StatusTurno.FECHADO)
                .map(TurnoResponse::from);
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    @Transactional(readOnly = true)
    public List<TurnoResponse> listar(AuthenticatedUser usuarioAtual, UUID pacienteId, StatusTurno status) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        List<Turno> turnos = turnoRepository.findByPacienteIdOrderByInicioDesc(pacienteId);
        if (status != null) {
            turnos = turnos.stream().filter(turno -> turno.getStatus() == status).toList();
        }
        return turnos.stream().map(TurnoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TurnoResponse buscar(AuthenticatedUser usuarioAtual, UUID turnoId) {
        return TurnoResponse.from(carregarComAcesso(usuarioAtual, turnoId));
    }

    private Turno carregarComAcesso(AuthenticatedUser usuarioAtual, UUID turnoId) {
        Turno turno = turnoRepository.findById(turnoId)
                .orElseThrow(() -> new ResourceNotFoundException("Turno não encontrado"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, turno.getPaciente().getId());
        return turno;
    }
}
