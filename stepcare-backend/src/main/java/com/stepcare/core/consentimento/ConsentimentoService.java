package com.stepcare.core.consentimento;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Consentimento LGPD dos dados de saúde. O titular capaz consente por si (TITULAR no app, ou
 * TITULAR_PRESENCIAL registrado pelo Responsável); só curador ou pais de criança/adolescente usam
 * RESPONSAVEL_LEGAL. O cuidador não registra consentimento.
 */
@Service
public class ConsentimentoService {

    public static final String VERSAO_TERMO = "2026-10";

    private final ConsentimentoRepository repository;
    private final PacienteAccessService pacienteAccessService;
    private final UsuarioRepository usuarioRepository;

    public ConsentimentoService(ConsentimentoRepository repository, PacienteAccessService pacienteAccessService,
                                UsuarioRepository usuarioRepository) {
        this.repository = repository;
        this.pacienteAccessService = pacienteAccessService;
        this.usuarioRepository = usuarioRepository;
    }

    public record StatusResponse(boolean vigente, String versaoTermo, String versaoAtual, Consentimento.Forma forma,
                                 String registradoPorNome, Instant registradoEm, boolean desatualizado) {
    }

    @Transactional(readOnly = true)
    public StatusResponse status(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return montar(pacienteId);
    }

    @Transactional
    public StatusResponse registrar(AuthenticatedUser usuarioAtual, UUID pacienteId, Consentimento.Forma formaPedida) {
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        Consentimento.Forma forma = switch (usuarioAtual.role()) {
            // o paciente com login próprio sempre consente como titular
            case PACIENTE -> Consentimento.Forma.TITULAR;
            case RESPONSAVEL, ADMIN_ORG -> {
                if (formaPedida == null || formaPedida == Consentimento.Forma.TITULAR) {
                    throw new IllegalArgumentException(
                            "Informe se o próprio paciente concordou ou se você é o responsável legal");
                }
                yield formaPedida;
            }
            case CUIDADOR -> throw new AccessDeniedTenantException("O cuidador não registra consentimento");
        };

        repository.findFirstByPacienteIdAndRevogadoEmIsNullOrderByCriadoEmDesc(pacienteId)
                .ifPresent(anterior -> anterior.setRevogadoEm(Instant.now()));

        Consentimento consentimento = new Consentimento();
        consentimento.setPaciente(paciente);
        consentimento.setVersaoTermo(VERSAO_TERMO);
        consentimento.setForma(forma);
        consentimento.setRegistradoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
        repository.save(consentimento);
        return montar(pacienteId);
    }

    @Transactional
    public StatusResponse revogar(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        if (usuarioAtual.role() == RolePrincipal.CUIDADOR) {
            throw new AccessDeniedTenantException("O cuidador não revoga consentimento");
        }
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        repository.findFirstByPacienteIdAndRevogadoEmIsNullOrderByCriadoEmDesc(pacienteId)
                .ifPresent(c -> c.setRevogadoEm(Instant.now()));
        return montar(pacienteId);
    }

    private StatusResponse montar(UUID pacienteId) {
        return repository.findFirstByPacienteIdAndRevogadoEmIsNullOrderByCriadoEmDesc(pacienteId)
                .map(c -> new StatusResponse(true, c.getVersaoTermo(), VERSAO_TERMO, c.getForma(),
                        c.getRegistradoPor().getNome(), c.getCriadoEm(), !VERSAO_TERMO.equals(c.getVersaoTermo())))
                .orElse(new StatusResponse(false, null, VERSAO_TERMO, null, null, null, false));
    }
}
