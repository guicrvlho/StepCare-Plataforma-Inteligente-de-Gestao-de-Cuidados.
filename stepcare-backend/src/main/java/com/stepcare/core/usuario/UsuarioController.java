package com.stepcare.core.usuario;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.usuario.dto.UsuarioResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** "Quem sou eu": usado pelo frontend para resolver nome/role/familiaId a partir da sessão (dev header ou JWT). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final CurrentUserProvider currentUserProvider;

    public UsuarioController(UsuarioRepository usuarioRepository, CurrentUserProvider currentUserProvider) {
        this.usuarioRepository = usuarioRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/me")
    public UsuarioResponse me() {
        AuthenticatedUser usuarioAtual = currentUserProvider.getCurrentUser();
        Usuario usuario = usuarioRepository.findById(usuarioAtual.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado"));
        return UsuarioResponse.from(usuario);
    }
}
