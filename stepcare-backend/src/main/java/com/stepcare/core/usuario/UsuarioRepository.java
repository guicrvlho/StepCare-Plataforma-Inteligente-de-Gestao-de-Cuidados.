package com.stepcare.core.usuario;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByKeycloakId(String keycloakId);

    List<Usuario> findByFamiliaIdAndRolePrincipal(UUID familiaId, RolePrincipal rolePrincipal);
}
