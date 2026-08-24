package com.stepcare.common.security;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.core.usuario.RolePrincipal;

import java.util.Set;

/** Checagem de role compartilhada pelos services, para não duplicar a mesma condição em cada um. */
public final class AuthorizationUtils {

    private AuthorizationUtils() {
    }

    public static void exigirRole(AuthenticatedUser usuarioAtual, String mensagem, RolePrincipal... permitidos) {
        if (Set.of(permitidos).contains(usuarioAtual.role())) {
            return;
        }
        throw new AccessDeniedTenantException(mensagem);
    }
}
