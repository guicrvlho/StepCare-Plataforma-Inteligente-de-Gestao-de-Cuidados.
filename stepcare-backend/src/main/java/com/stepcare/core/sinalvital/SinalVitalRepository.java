package com.stepcare.core.sinalvital;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SinalVitalRepository extends JpaRepository<SinalVital, UUID> {

    List<SinalVital> findByPacienteIdAndMedidoEmAfterOrderByMedidoEmAsc(UUID pacienteId, Instant depoisDe);
}
