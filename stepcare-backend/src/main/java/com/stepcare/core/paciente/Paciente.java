package com.stepcare.core.paciente;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.familia.Familia;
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
import jakarta.persistence.OneToOne;
import com.stepcare.core.usuario.Usuario;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "paciente")
@Getter
@Setter
@NoArgsConstructor
public class Paciente extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "familia_id", nullable = false)
    private Familia familia;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Enumerated(EnumType.STRING)
    @Column(name = "modulo_ativo", nullable = false, length = 10)
    private ModuloAtivo moduloAtivo = ModuloAtivo.IDOSO;

    @Column(name = "foto_url", length = 255)
    private String fotoUrl;

    @Column(columnDefinition = "text")
    private String alergias;

    @Column(columnDefinition = "text")
    private String fobias;

    @Column(name = "contato_emergencia", length = 150)
    private String contatoEmergencia;

    @Column(name = "medico_responsavel", length = 150)
    private String medicoResponsavel;

    @Column(nullable = false)
    private boolean ativo = true;

    /** Check-in diário: a partir de checkinHorario o paciente confirma que está bem. */
    @Column(name = "checkin_ativo", nullable = false)
    private boolean checkinAtivo = false;

    @Column(name = "checkin_horario")
    private java.time.LocalTime checkinHorario;

    @Column(name = "checkin_tolerancia_min", nullable = false)
    private int checkinToleranciaMin = 120;

    /** Login próprio do paciente (perfil PACIENTE), criado pelo Responsável. Nulo se não houver. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
}
