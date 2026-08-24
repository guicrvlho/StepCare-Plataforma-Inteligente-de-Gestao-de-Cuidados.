package com.stepcare.core.convitecuidador;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConviteCuidadorRepository extends JpaRepository<ConviteCuidador, UUID> {

    Optional<ConviteCuidador> findByToken(String token);

    List<ConviteCuidador> findByFamiliaIdOrderByCriadoEmDesc(UUID familiaId);
}
