package com.stepcare.core.consentimento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConsentimentoRepository extends JpaRepository<Consentimento, UUID> {

    /** Consentimento vigente: o mais recente não revogado. */
    Optional<Consentimento> findFirstByPacienteIdAndRevogadoEmIsNullOrderByCriadoEmDesc(UUID pacienteId);
}
