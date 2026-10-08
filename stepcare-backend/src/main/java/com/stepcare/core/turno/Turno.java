package com.stepcare.core.turno;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.usuario.Usuario;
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

@Entity
@Table(name = "turno")
@Getter
@Setter
@NoArgsConstructor
public class Turno extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuidador_id", nullable = false)
    private Usuario cuidador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @Column(nullable = false)
    private Instant inicio;

    private Instant fim;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatusTurno status = StatusTurno.ABERTO;

    @Column(name = "resumo_abertura", columnDefinition = "text")
    private String resumoAbertura;

    @Column(name = "resumo_fechamento", columnDefinition = "text")
    private String resumoFechamento;

    /** Passagem de plantão: o que foi feito, o que ficou pendente e recado para quem assume. */
    @Column(name = "passagem_feito", columnDefinition = "text")
    private String passagemFeito;

    @Column(name = "passagem_pendencias", columnDefinition = "text")
    private String passagemPendencias;

    @Column(name = "passagem_recado", columnDefinition = "text")
    private String passagemRecado;
}
