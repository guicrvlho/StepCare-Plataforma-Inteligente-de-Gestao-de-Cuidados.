package com.stepcare.core.usuario.dto;

import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;

import java.util.UUID;

public record UsuarioResponse(UUID id, String nome, String email, String telefone, RolePrincipal rolePrincipal, UUID familiaId) {

    public static UsuarioResponse from(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getRolePrincipal(),
                usuario.getFamilia() != null ? usuario.getFamilia().getId() : null);
    }
}
