package com.stepcare.core.checklist;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.turno.StatusTurno;
import com.stepcare.core.turno.Turno;
import com.stepcare.core.turno.TurnoRepository;
import com.stepcare.core.usuario.RolePrincipal;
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
public class ChecklistService {

    private final ChecklistItemRepository itemRepository;
    private final ChecklistMarcacaoRepository marcacaoRepository;
    private final TurnoRepository turnoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteAccessService pacienteAccessService;

    public ChecklistService(ChecklistItemRepository itemRepository, ChecklistMarcacaoRepository marcacaoRepository,
                            TurnoRepository turnoRepository, UsuarioRepository usuarioRepository,
                            PacienteAccessService pacienteAccessService) {
        this.itemRepository = itemRepository;
        this.marcacaoRepository = marcacaoRepository;
        this.turnoRepository = turnoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteAccessService = pacienteAccessService;
    }

    public record ItemResponse(UUID id, String descricao, int ordem) {
        static ItemResponse from(ChecklistItem item) {
            return new ItemResponse(item.getId(), item.getDescricao(), item.getOrdem());
        }
    }

    public record ItemDoTurnoResponse(UUID itemId, String descricao, boolean feito, Instant feitoEm, String feitoPorNome) {
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> listarItens(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return itemRepository.findByPacienteIdAndAtivoTrueOrderByOrdemAscCriadoEmAsc(pacienteId).stream()
                .map(ItemResponse::from)
                .toList();
    }

    @Transactional
    public ItemResponse criarItem(AuthenticatedUser usuarioAtual, UUID pacienteId, String descricao) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável define a rotina do paciente",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("Descreva o item da rotina");
        }
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        int proximaOrdem = itemRepository.findByPacienteIdAndAtivoTrueOrderByOrdemAscCriadoEmAsc(pacienteId).size();

        ChecklistItem item = new ChecklistItem();
        item.setPaciente(paciente);
        item.setDescricao(descricao.trim());
        item.setOrdem(proximaOrdem);
        return ItemResponse.from(itemRepository.save(item));
    }

    @Transactional
    public void removerItem(AuthenticatedUser usuarioAtual, UUID itemId) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável define a rotina do paciente",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        ChecklistItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item da rotina não encontrado"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, item.getPaciente().getId());
        // mantém o histórico dos turnos que já marcaram este item
        item.setAtivo(false);
    }

    @Transactional(readOnly = true)
    public List<ItemDoTurnoResponse> checklistDoTurno(AuthenticatedUser usuarioAtual, UUID turnoId) {
        Turno turno = carregarTurno(usuarioAtual, turnoId);
        return montar(turno);
    }

    @Transactional
    public List<ItemDoTurnoResponse> marcar(AuthenticatedUser usuarioAtual, UUID turnoId, UUID itemId, boolean feito) {
        Turno turno = carregarTurno(usuarioAtual, turnoId);
        if (turno.getStatus() != StatusTurno.ABERTO) {
            throw new IllegalArgumentException("A rotina só pode ser marcada com o turno aberto");
        }
        if (usuarioAtual.role() == RolePrincipal.CUIDADOR && !turno.getCuidador().getId().equals(usuarioAtual.usuarioId())) {
            throw new AccessDeniedTenantException("Este turno é de outro cuidador");
        }
        ChecklistItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item da rotina não encontrado"));
        if (!item.getPaciente().getId().equals(turno.getPaciente().getId())) {
            throw new IllegalArgumentException("Item não pertence a este paciente");
        }

        var existente = marcacaoRepository.findByTurnoIdAndItemId(turnoId, itemId);
        if (feito && existente.isEmpty()) {
            ChecklistMarcacao marcacao = new ChecklistMarcacao();
            marcacao.setTurno(turno);
            marcacao.setItem(item);
            marcacao.setFeitoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
            marcacaoRepository.save(marcacao);
        } else if (!feito) {
            existente.ifPresent(marcacaoRepository::delete);
        }
        return montar(turno);
    }

    /** Ex.: "Rotina: 4 de 6 itens feitos" — usado no alerta de turno fechado. Null se não há rotina. */
    @Transactional(readOnly = true)
    public String resumoDoTurno(Turno turno) {
        List<ItemDoTurnoResponse> itens = montar(turno);
        if (itens.isEmpty()) {
            return null;
        }
        long feitos = itens.stream().filter(ItemDoTurnoResponse::feito).count();
        return "Rotina: " + feitos + " de " + itens.size() + " itens feitos.";
    }

    private List<ItemDoTurnoResponse> montar(Turno turno) {
        Map<UUID, ChecklistMarcacao> marcacoes = marcacaoRepository.findByTurnoId(turno.getId()).stream()
                .collect(Collectors.toMap(m -> m.getItem().getId(), Function.identity(), (a, b) -> a));
        return itemRepository.findByPacienteIdAndAtivoTrueOrderByOrdemAscCriadoEmAsc(turno.getPaciente().getId()).stream()
                .map(item -> {
                    ChecklistMarcacao m = marcacoes.get(item.getId());
                    return new ItemDoTurnoResponse(item.getId(), item.getDescricao(), m != null,
                            m != null ? m.getCriadoEm() : null, m != null ? m.getFeitoPor().getNome() : null);
                })
                .toList();
    }

    private Turno carregarTurno(AuthenticatedUser usuarioAtual, UUID turnoId) {
        Turno turno = turnoRepository.findById(turnoId)
                .orElseThrow(() -> new ResourceNotFoundException("Turno não encontrado"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, turno.getPaciente().getId());
        return turno;
    }
}
