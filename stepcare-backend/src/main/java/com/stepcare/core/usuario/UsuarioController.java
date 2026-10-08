package com.stepcare.core.usuario;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.usuario.dto.UsuarioResponse;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
        return UsuarioResponse.from(usuarioAtual());
    }

    /** Atualiza o telefone do próprio usuário (usado para receber alertas pelo WhatsApp). */
    @PutMapping("/me/telefone")
    @Transactional
    public UsuarioResponse atualizarTelefone(@RequestBody AtualizarTelefoneRequest request) {
        Usuario usuario = usuarioAtual();
        String telefone = request.telefone() == null ? null : request.telefone().trim();
        if (telefone != null && !telefone.isEmpty() && telefone.replaceAll("\\D", "").length() < 10) {
            throw new IllegalArgumentException("Informe o telefone com DDD (ex.: 11 98888-7777)");
        }
        usuario.setTelefone(telefone == null || telefone.isEmpty() ? null : telefone);
        return UsuarioResponse.from(usuario);
    }

    public record AtualizarTelefoneRequest(String telefone) {
    }

    private Usuario usuarioAtual() {
        AuthenticatedUser usuarioAtual = currentUserProvider.getCurrentUser();
        return usuarioRepository.findById(usuarioAtual.usuarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado"));
    }
}
