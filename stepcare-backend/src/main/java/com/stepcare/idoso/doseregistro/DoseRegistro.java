package com.stepcare.idoso.doseregistro;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.turno.Turno;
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

/**
 * A trava de dose dupla é reforçada em dois níveis: aqui no service (fase seguinte) e no banco,
 * via índice único parcial (medicamento_id, horario_previsto) WHERE status = 'OK' (ver V3 migration).
 */
@Entity
@Table(name = "dose_registro")
@Getter
@Setter
@NoArgsConstructor
public class DoseRegistro extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicamento_id", nullable = false)
    private Medicamento medicamento;

    /** Nulo quando o próprio paciente (ou o Responsável) confirma a dose fora de um turno. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turno_id")
    private Turno turno;

    @Column(name = "horario_previsto", nullable = false)
    private Instant horarioPrevisto;

    @Column(name = "horario_aplicado")
    private Instant horarioAplicado;

    @Column(name = "foto_url", length = 255)
    private String fotoUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "confirmado_por", nullable = false)
    private Usuario confirmadoPor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatusDose status;
}
