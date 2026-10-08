package com.stepcare.core.paciente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PacienteRepository extends JpaRepository<Paciente, UUID> {

    List<Paciente> findByFamiliaIdAndAtivoTrue(UUID familiaId);

    /** Uso obrigatório em toda leitura de paciente por id, para reforçar isolamento por tenant. */
    Optional<Paciente> findByIdAndFamiliaId(UUID id, UUID familiaId);

    List<Paciente> findByCheckinAtivoTrueAndAtivoTrue();

    /** O paciente que um usuário PACIENTE representa (login próprio). */
    Optional<Paciente> findByUsuarioId(UUID usuarioId);
}
