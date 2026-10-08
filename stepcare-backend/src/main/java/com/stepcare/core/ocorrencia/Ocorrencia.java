package com.stepcare.core.ocorrencia;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.turno.Turno;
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

import java.util.UUID;

@Entity
@Table(name = "ocorrencia")
@Getter
@Setter
@NoArgsConstructor
public class Ocorrencia extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    /** Nulo quando registrada fora de um turno (SOS do paciente, Responsável ou autocuidado). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turno_id")
    private Turno turno;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoOcorrencia tipo;

    @Column(columnDefinition = "text")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private GravidadeOcorrencia gravidade;

    @Column(name = "foto_url", length = 255)
    private String fotoUrl;

    /** Posição do marcador no silhueta do corpo (0-100, relativo à largura/altura do SVG). Nulo quando não se aplica. */
    @Column(name = "posicao_x")
    private Double posicaoX;

    @Column(name = "posicao_y")
    private Double posicaoY;

    /** Autor do registro; junto com criadoEm (Auditable) forma a trilha de auditoria exigida pela LGPD. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por", nullable = false)
    private Usuario registradoPor;
}
