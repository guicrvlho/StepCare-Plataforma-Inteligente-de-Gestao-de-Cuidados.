package com.stepcare.core.sinalvital;

import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class SinalVitalService {

    private static final int DIAS_PADRAO = 30;

    private final SinalVitalRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteAccessService pacienteAccessService;
    private final NotificacaoService notificacaoService;

    public SinalVitalService(SinalVitalRepository repository, UsuarioRepository usuarioRepository,
                             PacienteAccessService pacienteAccessService, NotificacaoService notificacaoService) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteAccessService = pacienteAccessService;
        this.notificacaoService = notificacaoService;
    }

    public record RegistrarRequest(TipoSinalVital tipo, Double valor, Double valor2, Instant medidoEm, String observacao) {
    }

    public record SinalResponse(UUID id, TipoSinalVital tipo, String rotulo, String unidade, Double valor, Double valor2,
                                String formatado, Instant medidoEm, boolean foraDaFaixa, String observacao,
                                String registradoPorNome) {
        static SinalResponse from(SinalVital s) {
            return new SinalResponse(s.getId(), s.getTipo(), s.getTipo().rotulo(), s.getTipo().unidade(), s.getValor(),
                    s.getValor2(), s.getTipo().formatar(s.getValor(), s.getValor2()), s.getMedidoEm(), s.isForaDaFaixa(),
                    s.getObservacao(), s.getRegistradoPor().getNome());
        }
    }

    @Transactional
    public SinalResponse registrar(AuthenticatedUser usuarioAtual, UUID pacienteId, RegistrarRequest request) {
        if (request.tipo() == null || request.valor() == null) {
            throw new IllegalArgumentException("Informe o tipo e o valor medido");
        }
        if (request.tipo() == TipoSinalVital.PRESSAO_ARTERIAL && request.valor2() == null) {
            throw new IllegalArgumentException("Informe a pressão máxima e a mínima (ex.: 12 por 8 = 120/80)");
        }
        if (request.valor() <= 0 || (request.valor2() != null && request.valor2() <= 0)) {
            throw new IllegalArgumentException("Os valores devem ser positivos");
        }
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);

        SinalVital sinal = new SinalVital();
        sinal.setPaciente(paciente);
        sinal.setTipo(request.tipo());
        sinal.setValor(request.valor());
        sinal.setValor2(request.tipo() == TipoSinalVital.PRESSAO_ARTERIAL ? request.valor2() : null);
        sinal.setMedidoEm(request.medidoEm() != null ? request.medidoEm() : Instant.now());
        sinal.setObservacao(request.observacao());
        sinal.setForaDaFaixa(request.tipo().foraDaFaixa(request.valor(), sinal.getValor2()));
        sinal.setRegistradoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
        sinal = repository.save(sinal);

        if (sinal.isForaDaFaixa()) {
            notificacaoService.notificarResponsaveis(paciente.getFamilia().getId(), TipoNotificacao.SINAL_VITAL_ALERTA,
                    sinal.getTipo().rotulo() + " fora da faixa: " + sinal.getTipo().formatar(sinal.getValor(), sinal.getValor2()),
                    paciente.getNome() + " — confira com o cuidador e, se persistir, com o médico.",
                    "SINAL:" + sinal.getId());
        }
        return SinalResponse.from(sinal);
    }

    @Transactional(readOnly = true)
    public List<SinalResponse> listar(AuthenticatedUser usuarioAtual, UUID pacienteId, Integer dias) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        int periodo = dias == null ? DIAS_PADRAO : Math.min(Math.max(dias, 1), 365);
        return repository.findByPacienteIdAndMedidoEmAfterOrderByMedidoEmAsc(pacienteId,
                        Instant.now().minus(periodo, ChronoUnit.DAYS)).stream()
                .map(SinalResponse::from)
                .toList();
    }
}
