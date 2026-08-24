package com.stepcare.core.convitecuidador;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.familia.Familia;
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

/**
 * Entidade não prevista na especificação original (seção 3.1 só citava o fluxo "convite de cuidador"
 * sem uma tabela dedicada). Foi necessária para persistir o token/estado do convite entre o
 * POST de criação e o POST de aceite.
 */
@Entity
@Table(name = "convite_cuidador")
@Getter
@Setter
@NoArgsConstructor
public class ConviteCuidador extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "familia_id", nullable = false)
    private Familia familia;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(nullable = false, unique = true, length = 100)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private StatusConvite status = StatusConvite.PENDENTE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "convidado_por", nullable = false)
    private Usuario convidadoPor;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;
}
