package com.stepcare.core.auth;

import com.stepcare.common.exception.InvalidCredentialsException;
import com.stepcare.core.auth.dto.LoginRequest;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import com.stepcare.core.usuario.dto.UsuarioResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UsuarioResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(request.email())
                .orElseThrow(() -> new InvalidCredentialsException(CREDENCIAIS_INVALIDAS));

        if (usuario.getSenhaHash() == null || !passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new InvalidCredentialsException(CREDENCIAIS_INVALIDAS);
        }

        return UsuarioResponse.from(usuario);
    }
}
