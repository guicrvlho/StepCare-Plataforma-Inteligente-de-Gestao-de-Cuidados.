package com.stepcare.core.familia;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.familia.dto.CriarFamiliaRequest;
import com.stepcare.core.familia.dto.FamiliaResponse;
import com.stepcare.core.familia.dto.OnboardingResponse;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import com.stepcare.core.usuario.dto.UsuarioResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class FamiliaService {

    private final FamiliaRepository familiaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public FamiliaService(FamiliaRepository familiaRepository, UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder) {
        this.familiaRepository = familiaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public OnboardingResponse criarFamilia(CriarFamiliaRequest request) {
        if (usuarioRepository.findByEmail(request.responsavelEmail()).isPresent()) {
            throw new IllegalArgumentException("Já existe um usuário cadastrado com este e-mail");
        }

        Familia familia = new Familia();
        familia.setNome(request.familiaNome());
        familia = familiaRepository.save(familia);

        Usuario responsavel = new Usuario();
        responsavel.setFamilia(familia);
        responsavel.setNome(request.responsavelNome());
        responsavel.setEmail(request.responsavelEmail());
        responsavel.setTelefone(request.responsavelTelefone());
        responsavel.setRolePrincipal(RolePrincipal.RESPONSAVEL);
        responsavel.setSenhaHash(passwordEncoder.encode(request.senha()));
        responsavel = usuarioRepository.save(responsavel);

        return new OnboardingResponse(FamiliaResponse.from(familia), UsuarioResponse.from(responsavel));
    }

    public FamiliaResponse buscarMinhaFamilia(AuthenticatedUser usuarioAtual) {
        UUID familiaId = usuarioAtual.familiaId();
        if (familiaId == null) {
            throw new ResourceNotFoundException("Usuário não está vinculado a nenhuma família");
        }
        Familia familia = familiaRepository.findById(familiaId)
                .orElseThrow(() -> new ResourceNotFoundException("Família não encontrada"));
        return FamiliaResponse.from(familia);
    }
}
