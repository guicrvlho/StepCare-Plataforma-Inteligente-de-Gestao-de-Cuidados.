package com.stepcare.idoso.reposicao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PedidoReposicaoRepository extends JpaRepository<PedidoReposicao, UUID> {

    List<PedidoReposicao> findByMedicamentoPacienteIdOrderByCriadoEmDesc(UUID pacienteId);

    boolean existsByMedicamentoIdAndStatus(UUID medicamentoId, PedidoReposicao.Status status);
}
