package com.stepcare.core.marcacaocorporal;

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

import java.util.UUID;

/** Anotação livre num ponto do modelo 3D do corpo do paciente (ex.: "dor no joelho"), sem vínculo com turno. */
@Entity
@Table(name = "marcacao_corporal")
@Getter
@Setter
@NoArgsConstructor
public class MarcacaoCorporal extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @Column(nullable = false, columnDefinition = "text")
    private String descricao;

    @Column(name = "posicao_x", nullable = false)
    private Double posicaoX;

    @Column(name = "posicao_y", nullable = false)
    private Double posicaoY;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criado_por", nullable = false)
    private Usuario criadoPor;
}
