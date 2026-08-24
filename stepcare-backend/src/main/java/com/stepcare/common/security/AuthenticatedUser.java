package com.stepcare.common.security;

import com.stepcare.core.usuario.RolePrincipal;

import java.util.UUID;

/** Principal resolvido a partir do contexto de segurança, independente da origem (dev mock ou JWT do Keycloak). */
public record AuthenticatedUser(UUID usuarioId, UUID familiaId, RolePrincipal role) {
}
