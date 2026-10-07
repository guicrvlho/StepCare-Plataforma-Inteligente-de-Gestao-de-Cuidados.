package com.stepcare.core.paciente;

import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.cuidadorpaciente.CuidadorPacienteRepository;
import com.stepcare.core.familia.FamiliaRepository;
import com.stepcare.core.paciente.dto.AtualizarPacienteRequest;
import com.stepcare.core.paciente.dto.CriarPacienteRequest;
import com.stepcare.core.paciente.dto.PacienteResponse;
import com.stepcare.core.usuario.RolePrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final FamiliaRepository familiaRepository;
    private final CuidadorPacienteRepository cuidadorPacienteRepository;
    private final PacienteAccessService pacienteAccessService;

    public PacienteService(PacienteRepository pacienteRepository,
                            FamiliaRepository familiaRepository,
                            CuidadorPacienteRepository cuidadorPacienteRepository,
                            PacienteAccessService pacienteAccessService) {
        this.pacienteRepository = pacienteRepository;
        this.familiaRepository = familiaRepository;
        this.cuidadorPacienteRepository = cuidadorPacienteRepository;
        this.pacienteAccessService = pacienteAccessService;
    }

    @Transactional
    public PacienteResponse criar(AuthenticatedUser usuarioAtual, CriarPacienteRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode cadastrar pacientes",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);

        Paciente paciente = new Paciente();
        paciente.setFamilia(familiaRepository.getReferenceById(usuarioAtual.familiaId()));
        paciente.setNome(request.nome());
        paciente.setDataNascimento(request.dataNascimento());
        paciente.setModuloAtivo(request.moduloAtivo() != null ? request.moduloAtivo() : ModuloAtivo.IDOSO);
        paciente.setFotoUrl(request.fotoUrl());
        paciente.setAlergias(request.alergias());
        paciente.setFobias(request.fobias());
        paciente.setContatoEmergencia(request.contatoEmergencia());
        paciente.setMedicoResponsavel(request.medicoResponsavel());

        return PacienteResponse.from(pacienteRepository.save(paciente));
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar(AuthenticatedUser usuarioAtual) {
        List<Paciente> pacientes = usuarioAtual.role() == RolePrincipal.CUIDADOR
                ? cuidadorPacienteRepository.findByCuidadorIdAndAtivoTrue(usuarioAtual.usuarioId()).stream()
                    .map(com.stepcare.core.cuidadorpaciente.CuidadorPaciente::getPaciente)
                    .toList()
                : pacienteRepository.findByFamiliaIdAndAtivoTrue(usuarioAtual.familiaId());

        return pacientes.stream().map(PacienteResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscar(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        return PacienteResponse.from(pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId));
    }

    @Transactional
    public PacienteResponse atualizar(AuthenticatedUser usuarioAtual, UUID pacienteId, AtualizarPacienteRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode editar o cadastro do paciente",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);

        paciente.setNome(request.nome());
        paciente.setDataNascimento(request.dataNascimento());
        paciente.setModuloAtivo(request.moduloAtivo());
        paciente.setFotoUrl(request.fotoUrl());
        paciente.setAlergias(request.alergias());
        paciente.setFobias(request.fobias());
        paciente.setContatoEmergencia(request.contatoEmergencia());
        paciente.setMedicoResponsavel(request.medicoResponsavel());

        return PacienteResponse.from(paciente);
    }

    @Transactional
    public void inativar(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode remover pacientes",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        paciente.setAtivo(false);
    }
}
