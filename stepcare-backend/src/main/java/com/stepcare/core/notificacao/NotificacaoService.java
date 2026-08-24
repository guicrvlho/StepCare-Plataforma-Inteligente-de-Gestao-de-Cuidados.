package com.stepcare.core.notificacao;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.notificacao.dto.NotificacaoResponse;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final UsuarioRepository usuarioRepository;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, UsuarioRepository usuarioRepository) {
        this.notificacaoRepository = notificacaoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /** Usado pelos demais services (Turno, Ocorrência, Dose, Estoque) para avisar todos os Responsáveis da família. */
    @Transactional
    public void notificarResponsaveis(UUID familiaId, TipoNotificacao tipo, String titulo, String corpo, String referenciaEntidade) {
        List<Usuario> responsaveis = usuarioRepository.findByFamiliaIdAndRolePrincipal(familiaId, RolePrincipal.RESPONSAVEL);
        for (Usuario responsavel : responsaveis) {
            Notificacao notificacao = new Notificacao();
            notificacao.setDestinatario(responsavel);
            notificacao.setTipo(tipo);
            notificacao.setTitulo(titulo);
            notificacao.setCorpo(corpo);
            notificacao.setReferenciaEntidade(referenciaEntidade);
            notificacaoRepository.save(notificacao);
        }
    }

    /** Base do polling do feed: "since" é o timestamp da última notificação já recebida pelo cliente. */
    public List<NotificacaoResponse> listar(AuthenticatedUser usuarioAtual, Instant since) {
        Instant referencia = since != null ? since : Instant.EPOCH;
        return notificacaoRepository
                .findByDestinatarioIdAndCriadoEmAfterOrderByCriadoEmDesc(usuarioAtual.usuarioId(), referencia).stream()
                .map(NotificacaoResponse::from)
                .toList();
    }

    @Transactional
    public void marcarComoLida(AuthenticatedUser usuarioAtual, UUID notificacaoId) {
        Notificacao notificacao = notificacaoRepository.findById(notificacaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Notificação não encontrada"));

        if (!notificacao.getDestinatario().getId().equals(usuarioAtual.usuarioId())) {
            throw new AccessDeniedTenantException("Notificação não pertence ao usuário autenticado");
        }

        notificacao.setLida(true);
    }
}
