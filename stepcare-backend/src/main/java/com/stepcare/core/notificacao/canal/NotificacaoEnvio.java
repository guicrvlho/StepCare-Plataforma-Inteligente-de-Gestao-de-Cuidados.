package com.stepcare.core.notificacao.canal;

import com.stepcare.common.audit.Auditable;
import com.stepcare.core.notificacao.Notificacao;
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

/** Uma notificação entregue (ou simulada) por um canal externo, como o WhatsApp. */
@Entity
@Table(name = "notificacao_envio")
@Getter
@Setter
@NoArgsConstructor
public class NotificacaoEnvio extends Auditable {

    public enum Canal { WHATSAPP }

    public enum Status { SIMULADO, ENVIADO, FALHOU }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "notificacao_id", nullable = false)
    private Notificacao notificacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Canal canal;

    @Column(nullable = false, length = 30)
    private String destino;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(nullable = false, columnDefinition = "text")
    private String mensagem;
}
