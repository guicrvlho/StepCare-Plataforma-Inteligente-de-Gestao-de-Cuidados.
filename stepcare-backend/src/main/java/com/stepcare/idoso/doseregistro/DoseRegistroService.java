package com.stepcare.idoso.doseregistro;

import com.stepcare.common.exception.DoseDuplicadaException;
import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.storage.FileStorageService;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.turno.Turno;
import com.stepcare.core.turno.TurnoRepository;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.UsuarioRepository;
import com.stepcare.idoso.doseregistro.dto.CriarDoseRequest;
import com.stepcare.idoso.doseregistro.dto.DosePendenteResponse;
import com.stepcare.idoso.doseregistro.dto.DoseResponse;
import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamento;
import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamentoRepository;
import com.stepcare.idoso.medicamento.Medicamento;
import com.stepcare.idoso.medicamento.MedicamentoRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DoseRegistroService {

    private static final String SUBDIR = "doses";

    private final DoseRegistroRepository doseRegistroRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final EstoqueMedicamentoRepository estoqueMedicamentoRepository;
    private final TurnoRepository turnoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteAccessService pacienteAccessService;
    private final NotificacaoService notificacaoService;
    private final FileStorageService fileStorageService;

    public DoseRegistroService(DoseRegistroRepository doseRegistroRepository,
                                MedicamentoRepository medicamentoRepository,
                                EstoqueMedicamentoRepository estoqueMedicamentoRepository,
                                TurnoRepository turnoRepository,
                                UsuarioRepository usuarioRepository,
                                PacienteAccessService pacienteAccessService,
                                NotificacaoService notificacaoService,
                                FileStorageService fileStorageService) {
        this.doseRegistroRepository = doseRegistroRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.estoqueMedicamentoRepository = estoqueMedicamentoRepository;
        this.turnoRepository = turnoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteAccessService = pacienteAccessService;
        this.notificacaoService = notificacaoService;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public DoseResponse registrar(AuthenticatedUser usuarioAtual, CriarDoseRequest request, MultipartFile foto) {
        Medicamento medicamento = medicamentoRepository.findById(request.medicamentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Medicamento não encontrado"));
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, medicamento.getPaciente().getId());

        Turno turno = null;
        if (request.turnoId() != null) {
            turno = turnoRepository.findById(request.turnoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Turno não encontrado"));
            if (!turno.getPaciente().getId().equals(paciente.getId())) {
                throw new IllegalArgumentException("Turno informado não pertence a este paciente");
            }
        } else if (usuarioAtual.role() == RolePrincipal.CUIDADOR) {
            throw new IllegalArgumentException("O Cuidador confirma doses dentro de um turno aberto");
        }

        // OK e ATRASADO representam dose efetivamente administrada (só muda se foi no horário ou não);
        // PULADO não consome estoque nem exige foto, pois o medicamento não chegou a ser dado.
        boolean administrada = request.status() == StatusDose.OK || request.status() == StatusDose.ATRASADO;

        if (administrada && doseRegistroRepository
                .findByMedicamentoIdAndHorarioPrevistoAndStatus(medicamento.getId(), request.horarioPrevisto(), StatusDose.OK)
                .isPresent()) {
            throw new DoseDuplicadaException("Este medicamento já foi confirmado para este horário");
        }

        if (administrada && medicamento.isExigeFoto() && (foto == null || foto.isEmpty())) {
            throw new IllegalArgumentException("Este medicamento exige foto para confirmar a dose");
        }

        DoseRegistro dose = new DoseRegistro();
        dose.setMedicamento(medicamento);
        dose.setTurno(turno);
        dose.setHorarioPrevisto(request.horarioPrevisto());
        dose.setConfirmadoPor(usuarioRepository.getReferenceById(usuarioAtual.usuarioId()));
        dose.setStatus(request.status());

        if (administrada) {
            dose.setHorarioAplicado(Instant.now());
            if (foto != null && !foto.isEmpty()) {
                dose.setFotoUrl(fileStorageService.store(foto, SUBDIR));
            }
            decrementarEstoque(medicamento, paciente);
        }

        dose = doseRegistroRepository.save(dose);

        notificacaoService.notificarResponsaveis(paciente.getFamilia().getId(), TipoNotificacao.DOSE_REGISTRADA,
                medicamento.getNome() + ": " + request.status(),
                "Registrado por " + dose.getConfirmadoPor().getNome(), "DOSE:" + dose.getId());

        return DoseResponse.from(dose);
    }

    private void decrementarEstoque(Medicamento medicamento, Paciente paciente) {
        EstoqueMedicamento estoque = estoqueMedicamentoRepository.findByMedicamentoId(medicamento.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Estoque não encontrado para este medicamento"));

        estoque.setQuantidadeAtual(Math.max(0, estoque.getQuantidadeAtual() - 1));

        if (estoque.getQuantidadeAtual() <= estoque.getQuantidadeMinimaAlerta()) {
            notificacaoService.notificarResponsaveis(paciente.getFamilia().getId(), TipoNotificacao.ESTOQUE_BAIXO,
                    "Estoque baixo: " + medicamento.getNome(),
                    "Restam " + estoque.getQuantidadeAtual() + " " + estoque.getUnidade(),
                    "MEDICAMENTO:" + medicamento.getId());
        }
    }

    @Transactional(readOnly = true)
    public List<DoseResponse> listarPorTurno(AuthenticatedUser usuarioAtual, UUID turnoId) {
        Turno turno = turnoRepository.findById(turnoId)
                .orElseThrow(() -> new ResourceNotFoundException("Turno não encontrado"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, turno.getPaciente().getId());
        return doseRegistroRepository.findByTurnoIdOrderByHorarioPrevisto(turnoId).stream()
                .map(DoseResponse::from)
                .toList();
    }

    /** Cruza medicamento.horarios de hoje com o que já foi registrado, para saber o que falta confirmar. */
    @Transactional(readOnly = true)
    public List<DosePendenteResponse> listarPendentesHoje(AuthenticatedUser usuarioAtual, UUID pacienteId) {
        pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);

        ZoneId zona = ZoneId.systemDefault();
        LocalDate hoje = LocalDate.now(zona);
        Instant inicioDoDia = hoje.atStartOfDay(zona).toInstant();
        Instant fimDoDia = hoje.plusDays(1).atStartOfDay(zona).toInstant();

        List<Medicamento> medicamentos = medicamentoRepository.findByPacienteIdAndAtivoTrue(pacienteId);
        List<DoseRegistro> registradas = doseRegistroRepository.findByPacienteEPeriodo(pacienteId, inicioDoDia, fimDoDia);

        Set<String> jaRegistradas = registradas.stream()
                .map(registro -> registro.getMedicamento().getId() + "|" + registro.getHorarioPrevisto())
                .collect(Collectors.toSet());

        Instant agora = Instant.now();
        List<DosePendenteResponse> pendentes = new ArrayList<>();
        for (Medicamento medicamento : medicamentos) {
            for (LocalTime horario : medicamento.getHorarios()) {
                Instant horarioPrevisto = hoje.atTime(horario).atZone(zona).toInstant();
                // Dose prevista antes do cadastro do medicamento não existia: não fica pendente nem "atrasada".
                if (horarioPrevisto.isBefore(medicamento.getCriadoEm())) {
                    continue;
                }
                String chave = medicamento.getId() + "|" + horarioPrevisto;
                if (!jaRegistradas.contains(chave)) {
                    pendentes.add(new DosePendenteResponse(
                            medicamento.getId(),
                            medicamento.getNome(),
                            medicamento.isExigeFoto(),
                            horarioPrevisto,
                            horarioPrevisto.isBefore(agora)));
                }
            }
        }
        pendentes.sort(Comparator.comparing(DosePendenteResponse::horarioPrevisto));
        return pendentes;
    }

    public Resource carregarFoto(AuthenticatedUser usuarioAtual, UUID doseId) {
        DoseRegistro dose = doseRegistroRepository.findById(doseId)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de dose não encontrado"));
        pacienteAccessService.carregarComAcesso(usuarioAtual, dose.getMedicamento().getPaciente().getId());

        if (dose.getFotoUrl() == null) {
            throw new ResourceNotFoundException("Este registro não possui foto");
        }
        return fileStorageService.loadAsResource(dose.getFotoUrl());
    }
}
