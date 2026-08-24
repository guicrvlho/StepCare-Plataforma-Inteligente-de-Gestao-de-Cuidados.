package com.stepcare.idoso.estoquemedicamento;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EstoqueMedicamentoRepository extends JpaRepository<EstoqueMedicamento, UUID> {

    Optional<EstoqueMedicamento> findByMedicamentoId(UUID medicamentoId);

    @Query("""
            select e from EstoqueMedicamento e
            where e.medicamento.paciente.familia.id = :familiaId
              and e.quantidadeAtual <= e.quantidadeMinimaAlerta
            """)
    List<EstoqueMedicamento> findComEstoqueBaixoPorFamilia(@Param("familiaId") UUID familiaId);
}
