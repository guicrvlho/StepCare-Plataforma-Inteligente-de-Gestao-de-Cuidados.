package com.stepcare.core.convitecuidador;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.convitecuidador.dto.AceitarConviteRequest;
import com.stepcare.core.convitecuidador.dto.ConviteResponse;
import com.stepcare.core.convitecuidador.dto.CriarConviteRequest;
import com.stepcare.core.familia.FamiliaRepository;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import com.stepcare.core.usuario.dto.UsuarioResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class ConviteCuidadorService {

    private static final long DIAS_EXPIRACAO = 7;

    private final ConviteCuidadorRepository conviteCuidadorRepository;
    private final FamiliaRepository familiaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public ConviteCuidadorService(ConviteCuidadorRepository conviteCuidadorRepository,
                                   FamiliaRepository familiaRepository,
                                   UsuarioRepository usuarioRepository,
                                   PasswordEncoder passwordEncoder) {
        this.conviteCuidadorRepository = conviteCuidadorRepository;
        this.familiaRepository = familiaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ConviteResponse convidar(AuthenticatedUser usuarioAtual, CriarConviteRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode convidar cuidadores",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);

        ConviteCuidador convite = new ConviteCuidador();
        convite.setFamilia(familiaRepository.getReferenceById(usuarioAtual.familiaId()));
        convite.setEmail(request.email());
        convite.setToken(UUID.randomUUID().toString());
        convite.setStatus(StatusConvite.PENDENTE);
        convite.setConvidadoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
        convite.setExpiraEm(Instant.now().plus(DIAS_EXPIRACAO, ChronoUnit.DAYS));

        return ConviteResponse.from(conviteCuidadorRepository.save(convite));
    }

    /**
     * Auto-registro do cuidador (ver nota da etapa de segurança): sem Keycloak integrado ainda, o
     * aceite do convite cria diretamente o Usuario. Quando o Keycloak for decidido, este método passa
     * a apenas vincular um keycloakId já existente em vez de criar a conta.
     */
    @Transactional
    public UsuarioResponse aceitar(String token, AceitarConviteRequest request) {
        ConviteCuidador convite = conviteCuidadorRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Convite não encontrado"));

        if (convite.getStatus() == StatusConvite.EXPIRADO || convite.getExpiraEm().isBefore(Instant.now())) {
            convite.setStatus(StatusConvite.EXPIRADO);
            throw new IllegalArgumentException("Este convite expirou");
        }
        if (convite.getStatus() != StatusConvite.PENDENTE) {
            throw new IllegalArgumentException("Este convite já foi utilizado ou cancelado");
        }
        if (usuarioRepository.findByEmail(convite.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Já existe um usuário cadastrado com este e-mail");
        }

        Usuario cuidador = new Usuario();
        cuidador.setFamilia(convite.getFamilia());
        cuidador.setNome(request.nome());
        cuidador.setEmail(convite.getEmail());
        cuidador.setRolePrincipal(RolePrincipal.CUIDADOR);
        cuidador.setSenhaHash(passwordEncoder.encode(request.senha()));
        cuidador = usuarioRepository.save(cuidador);

        convite.setStatus(StatusConvite.ACEITO);

        return UsuarioResponse.from(cuidador);
    }

    public List<ConviteResponse> listar(AuthenticatedUser usuarioAtual) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode ver os convites enviados",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        return conviteCuidadorRepository.findByFamiliaIdOrderByCriadoEmDesc(usuarioAtual.familiaId()).stream()
                .map(ConviteResponse::from)
                .toList();
    }

    public List<UsuarioResponse> listarCuidadoresDaFamilia(AuthenticatedUser usuarioAtual) {
        return usuarioRepository.findByFamiliaIdAndRolePrincipal(usuarioAtual.familiaId(), RolePrincipal.CUIDADOR).stream()
                .map(UsuarioResponse::from)
                .toList();
    }
}
