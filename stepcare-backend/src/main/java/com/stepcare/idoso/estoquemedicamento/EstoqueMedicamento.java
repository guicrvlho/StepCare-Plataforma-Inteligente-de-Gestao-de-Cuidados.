package com.stepcare.idoso.estoquemedicamento;

import com.stepcare.common.audit.Auditable;
import com.stepcare.idoso.medicamento.Medicamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "estoque_medicamento")
@Getter
@Setter
@NoArgsConstructor
public class EstoqueMedicamento extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicamento_id", nullable = false, unique = true)
    private Medicamento medicamento;

    @Column(name = "quantidade_atual", nullable = false)
    private Integer quantidadeAtual;

    /** Quantidade cadastrada na última reposição; usada como referência para a barra de progresso do estoque. */
    @Column(name = "quantidade_inicial", nullable = false)
    private Integer quantidadeInicial;

    /** Quantidade mínima fixa definida manualmente pelo Responsável; abaixo disso dispara ESTOQUE_BAIXO. */
    @Column(name = "quantidade_minima_alerta", nullable = false)
    private Integer quantidadeMinimaAlerta;

    @Column(nullable = false, length = 20)
    private String unidade;
}
