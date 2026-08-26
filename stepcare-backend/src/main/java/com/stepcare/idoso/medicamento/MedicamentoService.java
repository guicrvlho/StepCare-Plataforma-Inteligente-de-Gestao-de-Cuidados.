package com.stepcare.idoso.medicamento;

import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.security.AuthorizationUtils;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamento;
import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamentoRepository;
import com.stepcare.idoso.medicamento.dto.AtualizarEstoqueRequest;
import com.stepcare.idoso.medicamento.dto.AtualizarMedicamentoRequest;
import com.stepcare.idoso.medicamento.dto.CriarMedicamentoRequest;
import com.stepcare.idoso.medicamento.dto.EstoqueResponse;
import com.stepcare.idoso.medicamento.dto.MedicamentoResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MedicamentoService {

    private final MedicamentoRepository medicamentoRepository;
    private final EstoqueMedicamentoRepository estoqueMedicamentoRepository;
    private final PacienteAccessService pacienteAccessService;
    private final NotificacaoService notificacaoService;

    public MedicamentoService(MedicamentoRepository medicamentoRepository,
                               EstoqueMedicamentoRepository estoqueMedicamentoRepository,
                               PacienteAccessService pacienteAccessService,
                               NotificacaoService notificacaoService) {
        this.medicamentoRepository = medicamentoRepository;
        this.estoqueMedicamentoRepository = estoqueMedicamentoRepository;
        this.pacienteAccessService = pacienteAccessService;
        this.notificacaoService = notificacaoService;
    }

    @Transactional
    public MedicamentoResponse criar(AuthenticatedUser usuarioAtual, UUID pacienteId, CriarMedicamentoRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode cadastrar medicamentos",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);

        Medicamento medicamento = new Medicamento();
        medicamento.setPaciente(paciente);
        medicamento.setNome(request.nome());
        medicamento.setDosagem(request.dosagem());
        medicamento.setVia(request.via());
        medicamento.setCategoria(request.categoria());
        medicamento.setHorarios(request.horarios());
        medicamento.setExigeFoto(request.exigeFoto());
        medicamento = medicamentoRepository.save(medicamento);

        EstoqueMedicamento estoque = new EstoqueMedicamento();
        estoque.setMedicamento(medicamento);
        estoque.setQuantidadeAtual(request.quantidadeInicial());
        estoque.setQuantidadeInicial(request.quantidadeInicial());
        estoque.setQuantidadeMinimaAlerta(request.quantidadeMinimaAlerta());
        estoque.setUnidade(request.unidade());
        estoque = estoqueMedicamentoRepository.save(estoque);

        return MedicamentoResponse.from(medicamento, estoque);
    }

    @Transactional(readOnly = true)
    public List<MedicamentoResponse> listar(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return medicamentoRepository.findByPacienteIdAndAtivoTrue(pacienteId).stream()
                .map(medicamento -> MedicamentoResponse.from(medicamento, carregarEstoque(medicamento.getId())))
                .toList();
    }

    @Transactional
    public MedicamentoResponse atualizar(AuthenticatedUser usuarioAtual, UUID medicamentoId, AtualizarMedicamentoRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode editar medicamentos",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Medicamento medicamento = carregarComAcesso(usuarioAtual, medicamentoId);

        medicamento.setNome(request.nome());
        medicamento.setDosagem(request.dosagem());
        medicamento.setVia(request.via());
        medicamento.setCategoria(request.categoria());
        medicamento.setHorarios(request.horarios());
        medicamento.setExigeFoto(request.exigeFoto());

        return MedicamentoResponse.from(medicamento, carregarEstoque(medicamento.getId()));
    }

    @Transactional
    public void inativar(AuthenticatedUser usuarioAtual, UUID medicamentoId) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode remover medicamentos",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Medicamento medicamento = carregarComAcesso(usuarioAtual, medicamentoId);
        medicamento.setAtivo(false);
    }

    public EstoqueResponse buscarEstoque(AuthenticatedUser usuarioAtual, UUID medicamentoId) {
        carregarComAcesso(usuarioAtual, medicamentoId);
        return EstoqueResponse.from(carregarEstoque(medicamentoId));
    }

    @Transactional
    public EstoqueResponse atualizarEstoque(AuthenticatedUser usuarioAtual, UUID medicamentoId, AtualizarEstoqueRequest request) {
        AuthorizationUtils.exigirRole(usuarioAtual, "Apenas o Responsável pode ajustar o estoque",
                RolePrincipal.RESPONSAVEL, RolePrincipal.ADMIN_ORG);
        Medicamento medicamento = carregarComAcesso(usuarioAtual, medicamentoId);
        EstoqueMedicamento estoque = carregarEstoque(medicamentoId);

        estoque.setQuantidadeAtual(request.quantidadeAtual());
        estoque.setQuantidadeMinimaAlerta(request.quantidadeMinimaAlerta());
        if (request.quantidadeAtual() > estoque.getQuantidadeInicial()) {
            // Repor com uma quantidade maior que a referência atual é tratado como uma nova "cartela cheia".
            estoque.setQuantidadeInicial(request.quantidadeAtual());
        }

        if (estoque.getQuantidadeAtual() <= estoque.getQuantidadeMinimaAlerta()) {
            notificacaoService.notificarResponsaveis(medicamento.getPaciente().getFamilia().getId(), TipoNotificacao.ESTOQUE_BAIXO,
                    "Estoque baixo: " + medicamento.getNome(),
                    "Restam " + estoque.getQuantidadeAtual() + " " + estoque.getUnidade(),
                    "MEDICAMENTO:" + medicamento.getId());
        }

        return EstoqueResponse.from(estoque);
    }

    private Medicamento carregarComAcesso(AuthenticatedUser usuarioAtual, UUID medicamentoId) {
        Medicamento medicamento = medicamentoRepository.findById(medicamentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Medicamento não encontrado"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, medicamento.getPaciente().getId());
        return medicamento;
    }

    private EstoqueMedicamento carregarEstoque(UUID medicamentoId) {
        return estoqueMedicamentoRepository.findByMedicamentoId(medicamentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Estoque não encontrado para este medicamento"));
    }
}
