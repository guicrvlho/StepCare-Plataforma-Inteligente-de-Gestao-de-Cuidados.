package com.stepcare.core.consentimento;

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

/** Registro (com histórico) do consentimento LGPD para os dados de saúde de um paciente. */
@Entity
@Table(name = "consentimento")
@Getter
@Setter
@NoArgsConstructor
public class Consentimento extends Auditable {

    public enum Forma { TITULAR, TITULAR_PRESENCIAL, RESPONSAVEL_LEGAL }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @Column(name = "versao_termo", nullable = false, length = 20)
    private String versaoTermo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Forma forma;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por", nullable = false)
    private Usuario registradoPor;

    @Column(name = "revogado_em")
    private Instant revogadoEm;
}
