package com.stepcare.core.cuidadorpaciente;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.cuidadorpaciente.dto.CuidadorPacienteResponse;
import com.stepcare.core.cuidadorpaciente.dto.VincularCuidadorRequest;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class CuidadorPacienteService {

    private final CuidadorPacienteRepository cuidadorPacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteAccessService pacienteAccessService;

    public CuidadorPacienteService(CuidadorPacienteRepository cuidadorPacienteRepository,
                                    UsuarioRepository usuarioRepository,
                                    PacienteAccessService pacienteAccessService) {
        this.cuidadorPacienteRepository = cuidadorPacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteAccessService = pacienteAccessService;
    }

    @Transactional
    public CuidadorPacienteResponse vincular(AuthenticatedUser usuarioAtual, UUID pacienteId, VincularCuidadorRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode gerenciar vínculos de cuidador",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);

        Usuario cuidador = usuarioRepository.findById(request.cuidadorId())
                .orElseThrow(() -> new ResourceNotFoundException("Cuidador não encontrado"));

        if (cuidador.getRolePrincipal() != RolePrincipal.CUIDADOR) {
            throw new IllegalArgumentException("Usuário informado não é um cuidador");
        }
        if (cuidador.getFamilia() == null || !cuidador.getFamilia().getId().equals(paciente.getFamilia().getId())) {
            throw new AccessDeniedTenantException("Cuidador não pertence à mesma família do paciente");
        }
        if (cuidadorPacienteRepository.existsByCuidadorIdAndPacienteIdAndAtivoTrue(cuidador.getId(), pacienteId)) {
            throw new IllegalArgumentException("Cuidador já está vinculado a este paciente");
        }

        CuidadorPaciente vinculo = new CuidadorPaciente();
        vinculo.setCuidador(cuidador);
        vinculo.setPaciente(paciente);
        vinculo.setDataInicio(LocalDate.now());
        vinculo.setAtivo(true);

        return CuidadorPacienteResponse.from(cuidadorPacienteRepository.save(vinculo));
    }

    @Transactional
    public void desvincular(AuthenticatedUser usuarioAtual, UUID pacienteId, UUID cuidadorId) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode gerenciar vínculos de cuidador",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);

        CuidadorPaciente vinculo = cuidadorPacienteRepository
                .findByCuidadorIdAndPacienteIdAndAtivoTrue(cuidadorId, pacienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Vínculo ativo não encontrado"));

        vinculo.setAtivo(false);
        vinculo.setDataFim(LocalDate.now());
    }

    @Transactional(readOnly = true)
    public List<CuidadorPacienteResponse> listarPorPaciente(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return cuidadorPacienteRepository.findByPacienteIdAndAtivoTrue(pacienteId).stream()
                .map(CuidadorPacienteResponse::from)
                .toList();
    }
}
