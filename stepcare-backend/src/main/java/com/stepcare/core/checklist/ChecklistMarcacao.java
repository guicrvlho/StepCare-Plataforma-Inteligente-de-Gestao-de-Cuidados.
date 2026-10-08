package com.stepcare.core.checklist;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.turno.Turno;
import com.stepcare.core.usuario.Usuario;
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

/** Item da rotina marcado como feito num turno; o horário é o criadoEm. */
@Entity
@Table(name = "checklist_marcacao")
@Getter
@Setter
@NoArgsConstructor
public class ChecklistMarcacao extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turno_id", nullable = false)
    private Turno turno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private ChecklistItem item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "feito_por", nullable = false)
    private Usuario feitoPor;
}
