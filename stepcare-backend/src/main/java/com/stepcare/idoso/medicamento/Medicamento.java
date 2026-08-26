package com.stepcare.idoso.medicamento;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.paciente.Paciente;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "medicamento")
@Getter
@Setter
@NoArgsConstructor
public class Medicamento extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 50)
    private String dosagem;

    @Column(length = 50)
    private String via;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategoriaMedicamento categoria = CategoriaMedicamento.OUTRO;

    @ElementCollection
    @CollectionTable(name = "medicamento_horario", joinColumns = @JoinColumn(name = "medicamento_id"))
    @Column(name = "horario", nullable = false)
    private List<LocalTime> horarios = new ArrayList<>();

    @Column(name = "exige_foto", nullable = false)
    private boolean exigeFoto = false;

    @Column(nullable = false)
    private boolean ativo = true;
}
