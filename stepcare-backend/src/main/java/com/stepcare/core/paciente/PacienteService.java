package com.stepcare.core.paciente;

import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.cuidadorpaciente.CuidadorPacienteRepository;
import com.stepcare.core.familia.FamiliaRepository;
import com.stepcare.core.paciente.dto.AtualizarPacienteRequest;
import com.stepcare.core.paciente.dto.CriarPacienteRequest;
import com.stepcare.core.paciente.dto.PacienteResponse;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public PacienteService(PacienteRepository pacienteRepository,
                            FamiliaRepository familiaRepository,
                            CuidadorPacienteRepository cuidadorPacienteRepository,
                            PacienteAccessService pacienteAccessService,
                            UsuarioRepository usuarioRepository,
                            PasswordEncoder passwordEncoder) {
        this.pacienteRepository = pacienteRepository;
        this.familiaRepository = familiaRepository;
        this.cuidadorPacienteRepository = cuidadorPacienteRepository;
        this.pacienteAccessService = pacienteAccessService;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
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
        List<Paciente> pacientes = switch (usuarioAtual.role()) {
            case CUIDADOR -> cuidadorPacienteRepository.findByCuidadorIdAndAtivoTrue(usuarioAtual.usuarioId()).stream()
                    .map(com.stepcare.core.cuidadorpaciente.CuidadorPaciente::getPaciente)
                    .toList();
            case PACIENTE -> pacienteRepository.findByUsuarioId(usuarioAtual.usuarioId()).stream().toList();
            case RESPONSAVEL, ADMIN_ORG -> pacienteRepository.findByFamiliaIdAndAtivoTrue(usuarioAtual.familiaId());
        };

        return pacientes.stream().map(PacienteResponse::from).toList();
    }

    /**
     * Cria o login próprio do paciente (perfil PACIENTE) para usar o App do Paciente: ver remédios do
     * dia, confirmar que tomou, responder o check-in e acionar o SOS. Só o Responsável cria.
     */
    @Transactional
    public PacienteResponse criarAcessoPaciente(AuthenticatedUser usuarioAtual, UUID pacienteId, String email, String senha) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode criar o acesso do paciente",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        if (paciente.getUsuario() != null) {
            throw new IllegalArgumentException("Este paciente já tem acesso próprio");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Informe um e-mail válido");
        }
        if (senha == null || senha.length() < 6) {
            throw new IllegalArgumentException("A senha precisa ter pelo menos 6 caracteres");
        }
        if (usuarioRepository.findByEmail(email.trim()).isPresent()) {
            throw new IllegalArgumentException("Já existe um usuário cadastrado com este e-mail");
        }

        Usuario usuario = new Usuario();
        usuario.setFamilia(paciente.getFamilia());
        usuario.setNome(paciente.getNome());
        usuario.setEmail(email.trim());
        usuario.setRolePrincipal(RolePrincipal.PACIENTE);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        paciente.setUsuario(usuarioRepository.save(usuario));
        return PacienteResponse.from(paciente);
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
