package com.stepcare.idoso.medicamento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedicamentoRepository extends JpaRepository<Medicamento, UUID> {

    List<Medicamento> findByPacienteIdAndAtivoTrue(UUID pacienteId);

    Optional<Medicamento> findByIdAndPacienteId(UUID id, UUID pacienteId);
}
