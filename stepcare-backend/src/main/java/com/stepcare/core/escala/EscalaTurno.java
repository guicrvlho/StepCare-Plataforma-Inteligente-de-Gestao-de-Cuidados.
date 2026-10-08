package com.stepcare.core.escala;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.familia.Familia;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/**
 * Turno agendado (escala): o Responsável planeja no calendário qual cuidador atende qual paciente
 * em cada período. Não confundir com {@link com.stepcare.core.turno.Turno}, que é o turno operacional
 * aberto/fechado pelo cuidador em tempo real.
 */
@Entity
@Table(name = "escala_turno")
@Getter
@Setter
@NoArgsConstructor
public class EscalaTurno extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "familia_id", nullable = false)
    private Familia familia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuidador_id", nullable = false)
    private Usuario cuidador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @Column(nullable = false)
    private Instant inicio;

    @Column(nullable = false)
    private Instant fim;

    @Column(columnDefinition = "text")
    private String observacao;

    /** Quando o alerta de plantão não iniciado foi disparado (nulo = ainda não alertado). */
    @Column(name = "alerta_nao_iniciado_em")
    private Instant alertaNaoIniciadoEm;
}
