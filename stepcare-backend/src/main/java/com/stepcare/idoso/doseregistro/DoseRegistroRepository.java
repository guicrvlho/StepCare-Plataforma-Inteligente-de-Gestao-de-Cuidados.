package com.stepcare.idoso.doseregistro;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoseRegistroRepository extends JpaRepository<DoseRegistro, UUID> {

    List<DoseRegistro> findByTurnoIdOrderByHorarioPrevisto(UUID turnoId);

    /** Checagem principal da trava de dose dupla antes de gravar um novo registro OK. */
    Optional<DoseRegistro> findByMedicamentoIdAndHorarioPrevistoAndStatus(
            UUID medicamentoId, Instant horarioPrevisto, StatusDose status);

    @Query("""
            select d from DoseRegistro d
            where d.medicamento.paciente.id = :pacienteId
              and d.horarioPrevisto between :inicio and :fim
            order by d.horarioPrevisto
            """)
    List<DoseRegistro> findByPacienteEPeriodo(
            @Param("pacienteId") UUID pacienteId,
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim);
}
