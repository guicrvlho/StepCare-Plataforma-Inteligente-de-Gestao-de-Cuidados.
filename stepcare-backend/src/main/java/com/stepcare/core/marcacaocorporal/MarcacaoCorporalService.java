package com.stepcare.core.marcacaocorporal;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.marcacaocorporal.dto.CriarMarcacaoCorporalRequest;
import com.stepcare.core.marcacaocorporal.dto.MarcacaoCorporalResponse;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MarcacaoCorporalService {

    private final MarcacaoCorporalRepository marcacaoCorporalRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteAccessService pacienteAccessService;

    public MarcacaoCorporalService(MarcacaoCorporalRepository marcacaoCorporalRepository,
                                    UsuarioRepository usuarioRepository,
                                    PacienteAccessService pacienteAccessService) {
        this.marcacaoCorporalRepository = marcacaoCorporalRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteAccessService = pacienteAccessService;
    }

    @Transactional
    public MarcacaoCorporalResponse criar(AuthenticatedUser usuarioAtual, UUID pacienteId, CriarMarcacaoCorporalRequest request) {
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);

        MarcacaoCorporal marcacao = new MarcacaoCorporal();
        marcacao.setPaciente(paciente);
        marcacao.setDescricao(request.descricao());
        marcacao.setPosicaoX(request.posicaoX());
        marcacao.setPosicaoY(request.posicaoY());
        marcacao.setCriadoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));

        return MarcacaoCorporalResponse.from(marcacaoCorporalRepository.save(marcacao));
    }

    @Transactional(readOnly = true)
    public List<MarcacaoCorporalResponse> listarPorPaciente(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return marcacaoCorporalRepository.findByPacienteIdOrderByCriadoEmDesc(pacienteId).stream()
                .map(MarcacaoCorporalResponse::from)
                .toList();
    }

    @Transactional
    public void remover(AuthenticatedUser usuarioAtual, UUID pacienteId, UUID marcacaoId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        MarcacaoCorporal marcacao = marcacaoCorporalRepository.findById(marcacaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Marcação não encontrada"));
        if (!marcacao.getPaciente().getId().equals(pacienteId)) {
            throw new ResourceNotFoundException("Marcação não encontrada");
        }
        marcacaoCorporalRepository.delete(marcacao);
    }
}
