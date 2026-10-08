package com.stepcare.core.checklist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChecklistMarcacaoRepository extends JpaRepository<ChecklistMarcacao, UUID> {

    List<ChecklistMarcacao> findByTurnoId(UUID turnoId);

    Optional<ChecklistMarcacao> findByTurnoIdAndItemId(UUID turnoId, UUID itemId);
}
