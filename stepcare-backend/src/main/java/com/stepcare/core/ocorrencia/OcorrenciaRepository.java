package com.stepcare.core.ocorrencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OcorrenciaRepository extends JpaRepository<Ocorrencia, UUID> {

    List<Ocorrencia> findByPacienteIdOrderByCriadoEmDesc(UUID pacienteId);

    List<Ocorrencia> findByTurnoIdOrderByCriadoEmDesc(UUID turnoId);
}
