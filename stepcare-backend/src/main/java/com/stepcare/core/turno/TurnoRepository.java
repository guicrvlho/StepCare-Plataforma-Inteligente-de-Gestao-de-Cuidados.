package com.stepcare.core.turno;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TurnoRepository extends JpaRepository<Turno, UUID> {

    Optional<Turno> findByPacienteIdAndStatus(UUID pacienteId, StatusTurno status);

    List<Turno> findByPacienteIdOrderByInicioDesc(UUID pacienteId);

    List<Turno> findByCuidadorIdOrderByInicioDesc(UUID cuidadorId);
}
