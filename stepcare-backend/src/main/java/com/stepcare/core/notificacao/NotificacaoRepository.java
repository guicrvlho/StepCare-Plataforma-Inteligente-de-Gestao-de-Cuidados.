package com.stepcare.core.notificacao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificacaoRepository extends JpaRepository<Notificacao, UUID> {

    /** Base do polling do feed: notificações do destinatário criadas após o último "since" enviado pelo cliente. */
    List<Notificacao> findByDestinatarioIdAndCriadoEmAfterOrderByCriadoEmDesc(UUID destinatarioId, Instant since);

    List<Notificacao> findByDestinatarioIdAndLidaFalseOrderByCriadoEmDesc(UUID destinatarioId);
}
