package com.stepcare.common.security;

import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Ponto único para obter o usuário autenticado, seja ele resolvido pelo DevAuthenticationFilter
 * (perfil dev) ou por um JWT do Keycloak (perfil real, via "sub" -> usuario.keycloak_id).
 */
@Component
public class CurrentUserProvider {

    private final UsuarioRepository usuarioRepository;

    public CurrentUserProvider(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public AuthenticatedUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new IllegalStateException("Nenhum usuário autenticado no contexto de segurança");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedUser authenticatedUser) {
            return authenticatedUser;
        }

        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            Usuario usuario = usuarioRepository.findByKeycloakId(jwt.getSubject())
                    .orElseThrow(() -> new IllegalStateException("Usuário não cadastrado para o token informado"));
            return new AuthenticatedUser(
                    usuario.getId(),
                    usuario.getFamilia() != null ? usuario.getFamilia().getId() : null,
                    usuario.getRolePrincipal());
        }

        throw new IllegalStateException("Tipo de autenticação não suportado: " + authentication.getClass());
    }
}
