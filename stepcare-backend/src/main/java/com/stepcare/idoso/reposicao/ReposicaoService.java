package com.stepcare.idoso.reposicao;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.UsuarioRepository;
import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamento;
import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamentoRepository;
import com.stepcare.idoso.medicamento.Medicamento;
import com.stepcare.idoso.medicamento.MedicamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Reposição de medicamentos: pede à farmácia parceira (via {@link FarmaciaCanal}), avisa a família
 * e, quando o pedido chega, soma a quantidade ao estoque.
 */
@Service
public class ReposicaoService {

    private final PedidoReposicaoRepository repository;
    private final MedicamentoRepository medicamentoRepository;
    private final EstoqueMedicamentoRepository estoqueRepository;
    private final PacienteAccessService pacienteAccessService;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoService notificacaoService;
    private final FarmaciaCanal farmaciaCanal;

    public ReposicaoService(PedidoReposicaoRepository repository, MedicamentoRepository medicamentoRepository,
                            EstoqueMedicamentoRepository estoqueRepository, PacienteAccessService pacienteAccessService,
                            UsuarioRepository usuarioRepository, NotificacaoService notificacaoService,
                            FarmaciaCanal farmaciaCanal) {
        this.repository = repository;
        this.medicamentoRepository = medicamentoRepository;
        this.estoqueRepository = estoqueRepository;
        this.pacienteAccessService = pacienteAccessService;
        this.usuarioRepository = usuarioRepository;
        this.notificacaoService = notificacaoService;
        this.farmaciaCanal = farmaciaCanal;
    }

    public record SolicitarRequest(String farmacia, Integer quantidade) {
    }

    public record PedidoResponse(UUID id, UUID medicamentoId, String medicamentoNome, String farmacia,
                                 Integer quantidade, String unidade, PedidoReposicao.Status status,
                                 String linkCompra, String protocolo, String solicitadoPorNome,
                                 Instant criadoEm, Instant recebidoEm) {
    }

    public List<String> farmacias() {
        return farmaciaCanal.farmaciasParceiras();
    }

    @Transactional
    public PedidoResponse solicitar(AuthenticatedUser usuarioAtual, UUID medicamentoId, SolicitarRequest request) {
        exigirQuemCompra(usuarioAtual);
        Medicamento medicamento = carregarMedicamento(usuarioAtual, medicamentoId);
        EstoqueMedicamento estoque = carregarEstoque(medicamentoId);

        String farmacia = request != null && request.farmacia() != null && !request.farmacia().isBlank()
                ? request.farmacia().trim() : farmaciaCanal.farmaciasParceiras().get(0);
        if (!farmaciaCanal.farmaciasParceiras().contains(farmacia)) {
            throw new IllegalArgumentException("Farmácia não é parceira: " + farmacia);
        }
        int quantidade = request != null && request.quantidade() != null ? request.quantidade() : sugerirQuantidade(estoque);
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade precisa ser maior que zero");
        }
        if (repository.existsByMedicamentoIdAndStatus(medicamentoId, PedidoReposicao.Status.SOLICITADO)) {
            throw new IllegalArgumentException("Já existe um pedido em aberto para " + medicamento.getNome());
        }

        FarmaciaCanal.Envio envio = farmaciaCanal.solicitar(farmacia, medicamento, quantidade);

        PedidoReposicao pedido = new PedidoReposicao();
        pedido.setMedicamento(medicamento);
        pedido.setFarmacia(farmacia);
        pedido.setQuantidade(quantidade);
        pedido.setLinkCompra(envio.linkCompra());
        pedido.setProtocolo(envio.protocolo());
        pedido.setSolicitadoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
        pedido = repository.save(pedido);

        notificacaoService.notificarResponsaveis(medicamento.getPaciente().getFamilia().getId(),
                TipoNotificacao.REPOSICAO_SOLICITADA,
                "Reposição pedida: " + medicamento.getNome(),
                quantidade + " " + estoque.getUnidade() + " na " + farmacia + " (protocolo " + envio.protocolo() + ")",
                "MEDICAMENTO:" + medicamento.getId());

        return toResponse(pedido, estoque.getUnidade());
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return repository.findByMedicamentoPacienteIdOrderByCriadoEmDesc(pacienteId).stream()
                .map(p -> toResponse(p, carregarEstoque(p.getMedicamento().getId()).getUnidade()))
                .toList();
    }

    /** Marca o pedido como recebido e soma a quantidade ao estoque. */
    @Transactional
    public PedidoResponse receber(AuthenticatedUser usuarioAtual, UUID pedidoId) {
        exigirQuemCompra(usuarioAtual);
        PedidoReposicao pedido = carregarPedidoAberto(usuarioAtual, pedidoId);
        EstoqueMedicamento estoque = carregarEstoque(pedido.getMedicamento().getId());

        int novaQuantidade = estoque.getQuantidadeAtual() + pedido.getQuantidade();
        estoque.setQuantidadeAtual(novaQuantidade);
        if (novaQuantidade > estoque.getQuantidadeInicial()) {
            estoque.setQuantidadeInicial(novaQuantidade);
        }
        pedido.setStatus(PedidoReposicao.Status.RECEBIDO);
        pedido.setRecebidoEm(Instant.now());
        return toResponse(pedido, estoque.getUnidade());
    }

    @Transactional
    public PedidoResponse cancelar(AuthenticatedUser usuarioAtual, UUID pedidoId) {
        exigirQuemCompra(usuarioAtual);
        PedidoReposicao pedido = carregarPedidoAberto(usuarioAtual, pedidoId);
        pedido.setStatus(PedidoReposicao.Status.CANCELADO);
        return toResponse(pedido, carregarEstoque(pedido.getMedicamento().getId()).getUnidade());
    }

    /** Repõe até a última "cartela cheia"; se o estoque nunca foi maior que o mínimo, pede o dobro do mínimo. */
    static int sugerirQuantidade(EstoqueMedicamento estoque) {
        int alvo = Math.max(estoque.getQuantidadeInicial(), estoque.getQuantidadeMinimaAlerta() * 2);
        return Math.max(1, alvo - Math.max(0, estoque.getQuantidadeAtual()));
    }

    private void exigirQuemCompra(AuthenticatedUser usuarioAtual) {
        AuthorizationUtils.exigirRole(usuarioAtual, "O cuidador não faz pedidos de reposição",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG, RolePrincipal.PACIENTE);
    }

    private PedidoReposicao carregarPedidoAberto(AuthenticatedUser usuarioAtual, UUID pedidoId) {
        PedidoReposicao pedido = repository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, pedido.getMedicamento().getPaciente().getId());
        if (pedido.getStatus() != PedidoReposicao.Status.SOLICITADO) {
            throw new IllegalArgumentException("Este pedido já foi " + pedido.getStatus().name().toLowerCase());
        }
        return pedido;
    }

    private Medicamento carregarMedicamento(AuthenticatedUser usuarioAtual, UUID medicamentoId) {
        Medicamento medicamento = medicamentoRepository.findById(medicamentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Medicamento não encontrado"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, medicamento.getPaciente().getId());
        return medicamento;
    }

    private EstoqueMedicamento carregarEstoque(UUID medicamentoId) {
        return estoqueRepository.findByMedicamentoId(medicamentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Estoque não encontrado para este medicamento"));
    }

    private PedidoResponse toResponse(PedidoReposicao p, String unidade) {
        return new PedidoResponse(p.getId(), p.getMedicamento().getId(), p.getMedicamento().getNome(), p.getFarmacia(),
                p.getQuantidade(), unidade, p.getStatus(), p.getLinkCompra(), p.getProtocolo(),
                p.getSolicitadoPor().getNome(), p.getCriadoEm(), p.getRecebidoEm());
    }
}
