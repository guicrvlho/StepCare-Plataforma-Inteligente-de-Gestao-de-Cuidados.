package com.stepcare.core.notificacao;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.notificacao.canal.NotificacaoEnvio;
import com.stepcare.core.notificacao.canal.NotificacaoEnvioRepository;
import com.stepcare.core.notificacao.canal.WhatsAppCanal;
import com.stepcare.core.notificacao.dto.EnvioResponse;
import com.stepcare.core.notificacao.dto.NotificacaoResponse;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoEnvioRepository envioRepository;
    private final WhatsAppCanal whatsAppCanal;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, UsuarioRepository usuarioRepository,
                              NotificacaoEnvioRepository envioRepository, WhatsAppCanal whatsAppCanal) {
        this.notificacaoRepository = notificacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.envioRepository = envioRepository;
        this.whatsAppCanal = whatsAppCanal;
    }

    /**
     * Usado pelos demais services para avisar todos os Responsáveis da família: grava a notificação
     * do feed e replica pelo WhatsApp para quem tem telefone cadastrado.
     */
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
            notificacao = notificacaoRepository.save(notificacao);
            whatsAppCanal.enviar(notificacao, responsavel);
        }
    }

    /** Base do polling do feed: "since" é o timestamp da última notificação já recebida pelo cliente. */
    @Transactional(readOnly = true)
    public List<NotificacaoResponse> listar(AuthenticatedUser usuarioAtual, Instant since) {
        Instant referencia = since != null ? since : Instant.EPOCH;
        List<Notificacao> notificacoes = notificacaoRepository
                .findByDestinatarioIdAndCriadoEmAfterOrderByCriadoEmDesc(usuarioAtual.usuarioId(), referencia);

        Map<UUID, NotificacaoEnvio> envioPorNotificacao = envioRepository
                .findByNotificacaoIdIn(notificacoes.stream().map(Notificacao::getId).toList()).stream()
                .collect(Collectors.toMap(e -> e.getNotificacao().getId(), Function.identity(), (a, b) -> a));

        return notificacoes.stream()
                .map(n -> NotificacaoResponse.from(n, envioPorNotificacao.get(n.getId())))
                .toList();
    }

    /** "Caixa de saída" do WhatsApp do usuário: o que foi (ou seria) enviado. */
    @Transactional(readOnly = true)
    public List<EnvioResponse> listarEnvios(AuthenticatedUser usuarioAtual) {
        return envioRepository.findTop30ByNotificacaoDestinatarioIdOrderByCriadoEmDesc(usuarioAtual.usuarioId()).stream()
                .map(EnvioResponse::from)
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
