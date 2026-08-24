package com.stepcare.common.security;

import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Autenticação simulada para desenvolvimento sem Keycloak: o cliente informa o usuário pelo header
 * "X-Debug-Usuario-Id" (UUID de um registro em `usuario`). Ativo somente quando o perfil "dev" está ativo
 * (ver SecurityConfig.DevSecurityConfig). Trocar pelo fluxo OIDC assim que o ambiente Keycloak for decidido.
 */
public class DevAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-Debug-Usuario-Id";

    private final UsuarioRepository usuarioRepository;

    public DevAuthenticationFilter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HEADER);
        if (header != null) {
            try {
                UUID usuarioId = UUID.fromString(header);
                Optional<Usuario> usuario = usuarioRepository.findById(usuarioId);
                usuario.ifPresent(this::autenticar);
            } catch (IllegalArgumentException ignored) {
                // header presente mas não é um UUID válido: segue sem autenticar, endpoint protegido responde 401
            }
        }
        filterChain.doFilter(request, response);
    }

    private void autenticar(Usuario usuario) {
        AuthenticatedUser authenticatedUser = new AuthenticatedUser(
                usuario.getId(),
                usuario.getFamilia() != null ? usuario.getFamilia().getId() : null,
                usuario.getRolePrincipal());

        var authority = new SimpleGrantedAuthority("ROLE_" + usuario.getRolePrincipal().name());
        var authentication = new UsernamePasswordAuthenticationToken(authenticatedUser, null, List.of(authority));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
