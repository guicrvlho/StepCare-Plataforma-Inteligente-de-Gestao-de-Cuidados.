package com.stepcare.core.cuidadorpaciente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CuidadorPacienteRepository extends JpaRepository<CuidadorPaciente, UUID> {

    List<CuidadorPaciente> findByCuidadorIdAndAtivoTrue(UUID cuidadorId);

    List<CuidadorPaciente> findByPacienteIdAndAtivoTrue(UUID pacienteId);

    Optional<CuidadorPaciente> findByCuidadorIdAndPacienteIdAndAtivoTrue(UUID cuidadorId, UUID pacienteId);

    /** Base da checagem de autorização: só pode agir sobre o paciente quem tem vínculo ativo. */
    boolean existsByCuidadorIdAndPacienteIdAndAtivoTrue(UUID cuidadorId, UUID pacienteId);
}
