package com.stepcare.core.turno;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TurnoRepository extends JpaRepository<Turno, UUID> {

    Optional<Turno> findByPacienteIdAndStatus(UUID pacienteId, StatusTurno status);

    List<Turno> findByPacienteIdOrderByInicioDesc(UUID pacienteId);

    List<Turno> findByCuidadorIdOrderByInicioDesc(UUID cuidadorId);

    boolean existsByCuidadorIdAndPacienteIdAndInicioAfter(UUID cuidadorId, UUID pacienteId, java.time.Instant depoisDe);

    /** Último turno encerrado do paciente: base da passagem de plantão para quem chega. */
    Optional<Turno> findFirstByPacienteIdAndStatusOrderByFimDesc(UUID pacienteId, StatusTurno status);

    List<Turno> findByCuidadorIdAndInicioBetweenOrderByInicioAsc(UUID cuidadorId, java.time.Instant de, java.time.Instant ate);
}
