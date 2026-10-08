package com.stepcare.core.paciente;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.cuidadorpaciente.CuidadorPacienteRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Porta única de leitura autorizada de Paciente: todo service que carrega um paciente a partir de
 * um id de rota deve passar por aqui, para manter o isolamento por tenant/vínculo (dado sensível
 * pela LGPD) centralizado em um único lugar em vez de repetido em cada service.
 */
@Component
public class PacienteAccessService {

    private final PacienteRepository pacienteRepository;
    private final CuidadorPacienteRepository cuidadorPacienteRepository;

    public PacienteAccessService(PacienteRepository pacienteRepository, CuidadorPacienteRepository cuidadorPacienteRepository) {
        this.pacienteRepository = pacienteRepository;
        this.cuidadorPacienteRepository = cuidadorPacienteRepository;
    }

    public Paciente carregarComAcesso(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        Paciente paciente = pacienteRepository.findById(pacienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente não encontrado"));

        boolean autorizado = switch (usuarioAtual.role()) {
            case CUIDADOR -> cuidadorPacienteRepository
                    .existsByCuidadorIdAndPacienteIdAndAtivoTrue(usuarioAtual.usuarioId(), pacienteId);
            case RESPONSAVEL, ADMIN_ORG -> paciente.getFamilia().getId().equals(usuarioAtual.familiaId());
            // o paciente com login próprio só enxerga o próprio registro, não o resto da família
            case PACIENTE -> paciente.getUsuario() != null && paciente.getUsuario().getId().equals(usuarioAtual.usuarioId());
        };

        if (!autorizado) {
            throw new AccessDeniedTenantException("Usuário não tem acesso a este paciente");
        }
        return paciente;
    }
}
