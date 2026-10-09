package com.stepcare.idoso.reposicao;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.idoso.medicamento.Medicamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Pedido de reposição de um medicamento junto a uma farmácia parceira. */
@Entity
@Table(name = "pedido_reposicao")
@Getter
@Setter
@NoArgsConstructor
public class PedidoReposicao extends Auditable {

    public enum Status { SOLICITADO, RECEBIDO, CANCELADO }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicamento_id", nullable = false)
    private Medicamento medicamento;

    @Column(nullable = false, length = 80)
    private String farmacia;

    @Column(nullable = false)
    private Integer quantidade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.SOLICITADO;

    @Column(name = "link_compra", length = 500)
    private String linkCompra;

    @Column(length = 40)
    private String protocolo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitado_por", nullable = false)
    private Usuario solicitadoPor;

    @Column(name = "recebido_em")
    private Instant recebidoEm;
}
