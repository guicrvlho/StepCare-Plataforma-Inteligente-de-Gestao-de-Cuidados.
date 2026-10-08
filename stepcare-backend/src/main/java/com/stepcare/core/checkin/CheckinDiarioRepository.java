package com.stepcare.core.checkin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface CheckinDiarioRepository extends JpaRepository<CheckinDiario, UUID> {

    Optional<CheckinDiario> findByPacienteIdAndData(UUID pacienteId, LocalDate data);
}
