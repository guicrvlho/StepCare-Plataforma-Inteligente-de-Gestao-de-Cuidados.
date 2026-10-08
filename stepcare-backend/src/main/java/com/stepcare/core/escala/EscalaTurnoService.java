package com.stepcare.core.escala;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.escala.dto.CriarEscalaRequest;
import com.stepcare.core.escala.dto.EscalaResponse;
import com.stepcare.core.familia.FamiliaRepository;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class EscalaTurnoService {

    private static final int MAX_REPETICOES = 52;

    private final EscalaTurnoRepository escalaTurnoRepository;
    private final UsuarioRepository usuarioRepository;
    private final FamiliaRepository familiaRepository;
    private final PacienteAccessService pacienteAccessService;

    public EscalaTurnoService(EscalaTurnoRepository escalaTurnoRepository,
                              UsuarioRepository usuarioRepository,
                              FamiliaRepository familiaRepository,
                              PacienteAccessService pacienteAccessService) {
        this.escalaTurnoRepository = escalaTurnoRepository;
        this.usuarioRepository = usuarioRepository;
        this.familiaRepository = familiaRepository;
        this.pacienteAccessService = pacienteAccessService;
    }

    @Transactional
    public List<EscalaResponse> criar(AuthenticatedUser usuarioAtual, CriarEscalaRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode montar a escala",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);

        if (!request.fim().isAfter(request.inicio())) {
            throw new IllegalArgumentException("O fim do turno deve ser depois do início");
        }

        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, request.pacienteId());
        Usuario cuidador = carregarCuidadorDaFamilia(usuarioAtual, request.cuidadorId());

        int repeticoes = request.repetirSemanas() == null ? 0 : Math.min(Math.max(request.repetirSemanas(), 0), MAX_REPETICOES);

        List<EscalaTurno> criados = new ArrayList<>();
        for (int semana = 0; semana <= repeticoes; semana++) {
            EscalaTurno escala = new EscalaTurno();
            escala.setFamilia(familiaRepository.getReferenceById(usuarioAtual.familiaId()));
            escala.setCuidador(cuidador);
            escala.setPaciente(paciente);
            escala.setInicio(request.inicio().plus(7L * semana, ChronoUnit.DAYS));
            escala.setFim(request.fim().plus(7L * semana, ChronoUnit.DAYS));
            escala.setObservacao(request.observacao());
            criados.add(escala);
        }

        return escalaTurnoRepository.saveAll(criados).stream().map(EscalaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<EscalaResponse> listar(AuthenticatedUser usuarioAtual, UUID cuidadorId, UUID pacienteId,
                                       Instant de, Instant ate) {
        List<EscalaTurno> escalas = (de != null && ate != null)
                ? escalaTurnoRepository.findByFamiliaIdAndInicioBetweenOrderByInicioAsc(usuarioAtual.familiaId(), de, ate)
                : escalaTurnoRepository.findByFamiliaIdOrderByInicioAsc(usuarioAtual.familiaId());

        return escalas.stream()
                .filter(e -> cuidadorId == null || e.getCuidador().getId().equals(cuidadorId))
                .filter(e -> pacienteId == null || e.getPaciente().getId().equals(pacienteId))
                .map(EscalaResponse::from)
                .toList();
    }

    /** Edita um turno agendado (só ele, sem afetar as repetições criadas junto). */
    @Transactional
    public EscalaResponse atualizar(AuthenticatedUser usuarioAtual, UUID escalaId, CriarEscalaRequest request) {
        EscalaTurno escala = carregarDaFamilia(usuarioAtual, escalaId);
        if (!request.fim().isAfter(request.inicio())) {
            throw new IllegalArgumentException("O fim do turno deve ser depois do início");
        }

        escala.setPaciente(pacienteAccessService.carregarComAcesso(usuarioAtual, request.pacienteId()));
        escala.setCuidador(carregarCuidadorDaFamilia(usuarioAtual, request.cuidadorId()));
        escala.setInicio(request.inicio());
        escala.setFim(request.fim());
        escala.setObservacao(request.observacao());
        // novo horário ou cuidador: o alerta de plantão não iniciado volta a valer
        escala.setAlertaNaoIniciadoEm(null);
        return EscalaResponse.from(escala);
    }

    @Transactional
    public void excluir(AuthenticatedUser usuarioAtual, UUID escalaId) {
        escalaTurnoRepository.delete(carregarDaFamilia(usuarioAtual, escalaId));
    }

    private EscalaTurno carregarDaFamilia(AuthenticatedUser usuarioAtual, UUID escalaId) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode alterar a escala",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);

        EscalaTurno escala = escalaTurnoRepository.findById(escalaId)
                .orElseThrow(() -> new ResourceNotFoundException("Turno agendado não encontrado"));
        if (!escala.getFamilia().getId().equals(usuarioAtual.familiaId())) {
            throw new AccessDeniedTenantException("Este turno não pertence à sua família");
        }
        return escala;
    }

    private Usuario carregarCuidadorDaFamilia(AuthenticatedUser usuarioAtual, UUID cuidadorId) {
        Usuario cuidador = usuarioRepository.findById(cuidadorId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuidador não encontrado"));
        if (cuidador.getRolePrincipal() != RolePrincipal.CUIDADOR) {
            throw new IllegalArgumentException("Usuário informado não é um cuidador");
        }
        if (cuidador.getFamilia() == null || !cuidador.getFamilia().getId().equals(usuarioAtual.familiaId())) {
            throw new AccessDeniedTenantException("Cuidador não pertence à sua família");
        }
        return cuidador;
    }
}
