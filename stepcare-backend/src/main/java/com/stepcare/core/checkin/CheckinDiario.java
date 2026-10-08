package com.stepcare.core.checkin;

import com.stepcare.common.audit.Auditable;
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
import java.time.LocalDate;
import java.util.UUID;

/** Um dia de check-in de um paciente: quando respondeu e se o alerta de ausência já saiu. */
@Entity
@Table(name = "checkin_diario")
@Getter
@Setter
@NoArgsConstructor
public class CheckinDiario extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @Column(nullable = false)
    private LocalDate data;

    @Column(name = "respondido_em")
    private Instant respondidoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "respondido_por")
    private Usuario respondidoPor;

    @Column(name = "alerta_enviado_em")
    private Instant alertaEnviadoEm;
}
