package com.stepcare.core.notificacao.canal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface NotificacaoEnvioRepository extends JpaRepository<NotificacaoEnvio, UUID> {

    List<NotificacaoEnvio> findByNotificacaoIdIn(Collection<UUID> notificacaoIds);

    List<NotificacaoEnvio> findTop30ByNotificacaoDestinatarioIdOrderByCriadoEmDesc(UUID destinatarioId);
}
