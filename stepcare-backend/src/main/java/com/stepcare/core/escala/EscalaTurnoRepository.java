package com.stepcare.core.escala;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface EscalaTurnoRepository extends JpaRepository<EscalaTurno, UUID> {

    List<EscalaTurno> findByFamiliaIdAndInicioBetweenOrderByInicioAsc(UUID familiaId, Instant de, Instant ate);

    List<EscalaTurno> findByFamiliaIdOrderByInicioAsc(UUID familiaId);
}
