package com.stepcare.core.notificacao.canal;

import com.stepcare.core.notificacao.Notificacao;
import com.stepcare.core.usuario.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Canal WhatsApp. Ainda sem credenciais da API oficial (WhatsApp Business / Meta), então monta a
 * mensagem, registra o envio como SIMULADO e loga. Quando houver token e número, a chamada HTTP à
 * Cloud API entra em {@link #enviar} e o status passa a ENVIADO/FALHOU.
 */
@Component
public class WhatsAppCanal {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppCanal.class);

    private final NotificacaoEnvioRepository envioRepository;

    public WhatsAppCanal(NotificacaoEnvioRepository envioRepository) {
        this.envioRepository = envioRepository;
    }

    public Optional<NotificacaoEnvio> enviar(Notificacao notificacao, Usuario destinatario) {
        String destino = normalizarTelefone(destinatario.getTelefone());
        if (destino == null) {
            return Optional.empty();
        }

        String mensagem = "*StepCare* — " + notificacao.getTitulo()
                + (notificacao.getCorpo() != null ? "\n" + notificacao.getCorpo() : "");

        NotificacaoEnvio envio = new NotificacaoEnvio();
        envio.setNotificacao(notificacao);
        envio.setCanal(NotificacaoEnvio.Canal.WHATSAPP);
        envio.setDestino(destino);
        envio.setStatus(NotificacaoEnvio.Status.SIMULADO);
        envio.setMensagem(mensagem);
        log.info("[WhatsApp simulado] para +{}: {}", destino, mensagem.replace('\n', ' '));
        return Optional.of(envioRepository.save(envio));
    }

    /** Mantém só dígitos e garante o DDI 55 para números brasileiros com DDD (10 ou 11 dígitos). */
    static String normalizarTelefone(String telefone) {
        if (telefone == null) {
            return null;
        }
        String digitos = telefone.replaceAll("\\D", "");
        if (digitos.length() == 10 || digitos.length() == 11) {
            return "55" + digitos;
        }
        return digitos.length() >= 12 ? digitos : null;
    }
}
