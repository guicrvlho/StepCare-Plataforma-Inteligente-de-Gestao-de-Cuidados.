package com.stepcare.core.ocorrencia;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.storage.FileStorageService;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.ocorrencia.dto.CriarOcorrenciaRequest;
import com.stepcare.core.ocorrencia.dto.OcorrenciaResponse;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.turno.Turno;
import com.stepcare.core.turno.TurnoRepository;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
public class OcorrenciaService {

    private static final String SUBDIR = "ocorrencias";

    private final OcorrenciaRepository ocorrenciaRepository;
    private final TurnoRepository turnoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteAccessService pacienteAccessService;
    private final NotificacaoService notificacaoService;
    private final FileStorageService fileStorageService;

    public OcorrenciaService(OcorrenciaRepository ocorrenciaRepository,
                              TurnoRepository turnoRepository,
                              UsuarioRepository usuarioRepository,
                              PacienteAccessService pacienteAccessService,
                              NotificacaoService notificacaoService,
                              FileStorageService fileStorageService) {
        this.ocorrenciaRepository = ocorrenciaRepository;
        this.turnoRepository = turnoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteAccessService = pacienteAccessService;
        this.notificacaoService = notificacaoService;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public OcorrenciaResponse registrar(AuthenticatedUser usuarioAtual, CriarOcorrenciaRequest request, MultipartFile foto) {
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, request.pacienteId());
        Turno turno = null;
        if (request.turnoId() != null) {
            turno = turnoRepository.findById(request.turnoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Turno não encontrado"));
            if (!turno.getPaciente().getId().equals(paciente.getId())) {
                throw new IllegalArgumentException("Turno informado não pertence a este paciente");
            }
        } else if (usuarioAtual.role() == RolePrincipal.CUIDADOR) {
            throw new IllegalArgumentException("O Cuidador registra ocorrências dentro de um turno aberto");
        }

        Ocorrencia ocorrencia = new Ocorrencia();
        ocorrencia.setPaciente(paciente);
        ocorrencia.setTurno(turno);
        ocorrencia.setTipo(request.tipo());
        ocorrencia.setDescricao(request.descricao());
        ocorrencia.setGravidade(request.gravidade());
        ocorrencia.setPosicaoX(request.posicaoX());
        ocorrencia.setPosicaoY(request.posicaoY());
        ocorrencia.setRegistradoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
        if (foto != null && !foto.isEmpty()) {
            ocorrencia.setFotoUrl(fileStorageService.store(foto, SUBDIR));
        }
        ocorrencia = ocorrenciaRepository.save(ocorrencia);

        notificacaoService.notificarResponsaveis(paciente.getFamilia().getId(), TipoNotificacao.OCORRENCIA_REGISTRADA,
                "Nova ocorrência: " + request.tipo(), paciente.getNome() + " - gravidade " + request.gravidade(),
                "OCORRENCIA:" + ocorrencia.getId());

        return OcorrenciaResponse.from(ocorrencia);
    }

    @Transactional
    public OcorrenciaResponse sos(AuthenticatedUser usuarioAtual, UUID pacienteId, String mensagem) {
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        var quem = usuarioRepository.getReferenceById(usuarioAtual.usuarioId());

        Ocorrencia ocorrencia = new Ocorrencia();
        ocorrencia.setPaciente(paciente);
        ocorrencia.setTipo(TipoOcorrencia.SOS);
        ocorrencia.setGravidade(GravidadeOcorrencia.ALTA);
        ocorrencia.setDescricao(mensagem == null || mensagem.isBlank() ? "Pedido de socorro pelo app" : mensagem.trim());
        ocorrencia.setRegistradoPor(quem);
        ocorrencia = ocorrenciaRepository.save(ocorrencia);

        notificacaoService.notificarResponsaveis(paciente.getFamilia().getId(), TipoNotificacao.SOS,
                "SOS: " + paciente.getNome() + " pediu ajuda",
                "Acionado por " + quem.getNome() + ". Ligue agora para confirmar. " + ocorrencia.getDescricao(),
                "OCORRENCIA:" + ocorrencia.getId());
        return OcorrenciaResponse.from(ocorrencia);
    }

    @Transactional(readOnly = true)
    public List<OcorrenciaResponse> listarPorPaciente(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return ocorrenciaRepository.findByPacienteIdOrderByCriadoEmDesc(pacienteId).stream()
                .map(OcorrenciaResponse::from)
                .toList();
    }

    public Resource carregarFoto(AuthenticatedUser usuarioAtual, UUID ocorrenciaId) {
        Ocorrencia ocorrencia = ocorrenciaRepository.findById(ocorrenciaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ocorrência não encontrada"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, ocorrencia.getPaciente().getId());

        if (ocorrencia.getFotoUrl() == null) {
            throw new ResourceNotFoundException("Esta ocorrência não possui foto");
        }
        return fileStorageService.loadAsResource(ocorrencia.getFotoUrl());
    }
}
