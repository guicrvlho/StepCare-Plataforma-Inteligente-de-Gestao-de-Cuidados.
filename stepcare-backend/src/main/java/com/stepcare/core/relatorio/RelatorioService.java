package com.stepcare.core.relatorio;

import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.checkin.CheckinDiarioRepository;
import com.stepcare.core.checklist.ChecklistService;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.ocorrencia.GravidadeOcorrencia;
import com.stepcare.core.ocorrencia.Ocorrencia;
import com.stepcare.core.ocorrencia.OcorrenciaRepository;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.paciente.PacienteRepository;
import com.stepcare.core.sinalvital.SinalVital;
import com.stepcare.core.sinalvital.SinalVitalRepository;
import com.stepcare.core.turno.Turno;
import com.stepcare.core.turno.TurnoRepository;
import com.stepcare.idoso.doseregistro.DoseRegistro;
import com.stepcare.idoso.doseregistro.DoseRegistroRepository;
import com.stepcare.idoso.doseregistro.StatusDose;
import com.stepcare.idoso.medicamento.Medicamento;
import com.stepcare.idoso.medicamento.MedicamentoRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Resumo do dia e relatório do período montados por regras a partir dos registros (sem IA).
 * Cada frase do resumo carrega a referência do registro de origem, para a família conferir a fonte.
 */
@Service
public class RelatorioService {

    static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm").withZone(ZONA);

    private final PacienteAccessService pacienteAccessService;
    private final PacienteRepository pacienteRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final DoseRegistroRepository doseRepository;
    private final OcorrenciaRepository ocorrenciaRepository;
    private final SinalVitalRepository sinalRepository;
    private final TurnoRepository turnoRepository;
    private final CheckinDiarioRepository checkinRepository;
    private final ChecklistService checklistService;
    private final NotificacaoService notificacaoService;

    public RelatorioService(PacienteAccessService pacienteAccessService, PacienteRepository pacienteRepository,
                            MedicamentoRepository medicamentoRepository, DoseRegistroRepository doseRepository,
                            OcorrenciaRepository ocorrenciaRepository, SinalVitalRepository sinalRepository,
                            TurnoRepository turnoRepository, CheckinDiarioRepository checkinRepository,
                            ChecklistService checklistService, NotificacaoService notificacaoService) {
        this.pacienteAccessService = pacienteAccessService;
        this.pacienteRepository = pacienteRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.doseRepository = doseRepository;
        this.ocorrenciaRepository = ocorrenciaRepository;
        this.sinalRepository = sinalRepository;
        this.turnoRepository = turnoRepository;
        this.checkinRepository = checkinRepository;
        this.checklistService = checklistService;
        this.notificacaoService = notificacaoService;
    }

    /** referencia: "DOSE:uuid", "OCORRENCIA:uuid", ... (null para frases agregadas). */
    public record Frase(String texto, String categoria, String referencia) {
    }

    public record ResumoDia(LocalDate data, String pacienteNome, List<Frase> frases) {
    }

    public record AdesaoMedicamento(String medicamento, int esperadas, int tomadas, int atrasadas, int puladas) {
    }

    public record TurnoLinha(String cuidador, Instant inicio, Instant fim, double horas, String pendencias) {
    }

    public record OcorrenciaLinha(Instant quando, String tipo, String gravidade, String descricao, String registradoPor) {
    }

    public record SinalLinha(Instant quando, String tipo, String valor, boolean foraDaFaixa) {
    }

    public record Relatorio(String pacienteNome, LocalDate de, LocalDate ate, List<AdesaoMedicamento> adesao,
                            List<SinalLinha> sinais, List<OcorrenciaLinha> ocorrencias, List<TurnoLinha> turnos,
                            String alergias, String medicoResponsavel) {
    }

    @Transactional(readOnly = true)
    public ResumoDia resumoDia(AuthenticatedUser usuarioAtual, UUID pacienteId, LocalDate data) {
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        return montarResumo(paciente, data != null ? data : LocalDate.now(ZONA));
    }

    @Transactional(readOnly = true)
    public Relatorio relatorio(AuthenticatedUser usuarioAtual, UUID pacienteId, int dias) {
        Paciente paciente = pacienteAccessService.carregarComAcesso(usuarioAtual, pacienteId);
        int periodo = Math.min(Math.max(dias, 1), 90);
        LocalDate ate = LocalDate.now(ZONA);
        LocalDate de = ate.minusDays(periodo - 1L);
        Instant inicio = de.atStartOfDay(ZONA).toInstant();
        Instant fim = ate.plusDays(1).atStartOfDay(ZONA).toInstant();

        List<DoseRegistro> doses = doseRepository.findByPacienteEPeriodo(pacienteId, inicio, fim);
        List<AdesaoMedicamento> adesao = new ArrayList<>();
        for (Medicamento m : medicamentoRepository.findByPacienteIdAndAtivoTrue(pacienteId)) {
            int esperadas = 0;
            for (LocalDate d = de; !d.isAfter(ate); d = d.plusDays(1)) {
                esperadas += dosesEsperadas(m, d, Instant.now());
            }
            List<DoseRegistro> doMed = doses.stream().filter(x -> x.getMedicamento().getId().equals(m.getId())).toList();
            adesao.add(new AdesaoMedicamento(m.getNome(), esperadas,
                    (int) doMed.stream().filter(x -> x.getStatus() == StatusDose.OK).count(),
                    (int) doMed.stream().filter(x -> x.getStatus() == StatusDose.ATRASADO).count(),
                    (int) doMed.stream().filter(x -> x.getStatus() == StatusDose.PULADO).count()));
        }

        List<SinalLinha> sinais = sinalRepository.findByPacienteIdAndMedidoEmAfterOrderByMedidoEmAsc(pacienteId, inicio).stream()
                .map(s -> new SinalLinha(s.getMedidoEm(), s.getTipo().rotulo(), s.getTipo().formatar(s.getValor(), s.getValor2()),
                        s.isForaDaFaixa()))
                .toList();
        List<OcorrenciaLinha> ocorrencias = ocorrenciaRepository.findByPacienteIdOrderByCriadoEmDesc(pacienteId).stream()
                .filter(o -> !o.getCriadoEm().isBefore(inicio))
                .map(o -> new OcorrenciaLinha(o.getCriadoEm(), o.getTipo().name(), o.getGravidade().name(),
                        o.getDescricao(), o.getRegistradoPor().getNome()))
                .toList();
        List<TurnoLinha> turnos = turnoRepository.findByPacienteIdOrderByInicioDesc(pacienteId).stream()
                .filter(t -> !t.getInicio().isBefore(inicio))
                .map(t -> new TurnoLinha(t.getCuidador().getNome(), t.getInicio(), t.getFim(),
                        t.getFim() == null ? 0 : Math.round(Duration.between(t.getInicio(), t.getFim()).toMinutes() / 6.0) / 10.0,
                        t.getPassagemPendencias()))
                .toList();

        return new Relatorio(paciente.getNome(), de, ate, adesao, sinais, ocorrencias, turnos,
                paciente.getAlergias(), paciente.getMedicoResponsavel());
    }

    /** Todo dia às 20h envia o resumo para a família de cada paciente com algum registro no dia. */
    @Scheduled(cron = "0 0 20 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public void enviarResumosDoDia() {
        LocalDate hoje = LocalDate.now(ZONA);
        for (Paciente paciente : pacienteRepository.findAll()) {
            if (!paciente.isAtivo()) {
                continue;
            }
            ResumoDia resumo = montarResumo(paciente, hoje);
            boolean teveAtividade = resumo.frases().stream().anyMatch(f -> f.referencia() != null);
            if (!teveAtividade) {
                continue;
            }
            String corpo = resumo.frases().stream().map(Frase::texto).collect(Collectors.joining("\n• ", "• ", ""));
            notificacaoService.notificarResponsaveis(paciente.getFamilia().getId(), TipoNotificacao.RESUMO_DIA,
                    "Resumo do dia: " + paciente.getNome(), corpo, "RESUMO:" + paciente.getId() + ":" + hoje);
        }
    }

    ResumoDia montarResumo(Paciente paciente, LocalDate data) {
        Instant inicio = data.atStartOfDay(ZONA).toInstant();
        Instant fim = data.plusDays(1).atStartOfDay(ZONA).toInstant();
        Instant agora = Instant.now();
        List<Frase> frases = new ArrayList<>();

        // Remédios
        List<DoseRegistro> doses = doseRepository.findByPacienteEPeriodo(paciente.getId(), inicio, fim);
        int esperadas = medicamentoRepository.findByPacienteIdAndAtivoTrue(paciente.getId()).stream()
                .mapToInt(m -> dosesEsperadas(m, data, agora)).sum();
        long tomadas = doses.stream().filter(d -> d.getStatus() != StatusDose.PULADO).count();
        if (esperadas > 0 || !doses.isEmpty()) {
            frases.add(new Frase("Remédios: " + tomadas + " de " + Math.max(esperadas, (int) tomadas)
                    + " doses previstas até agora foram dadas.", "MEDICACAO", null));
        }
        doses.stream().filter(d -> d.getStatus() == StatusDose.ATRASADO).forEach(d -> frases.add(new Frase(
                d.getMedicamento().getNome() + " das " + HORA.format(d.getHorarioPrevisto()) + " foi dado com atraso.",
                "MEDICACAO", "DOSE:" + d.getId())));
        doses.stream().filter(d -> d.getStatus() == StatusDose.PULADO).forEach(d -> frases.add(new Frase(
                d.getMedicamento().getNome() + " das " + HORA.format(d.getHorarioPrevisto()) + " não foi dado.",
                "MEDICACAO", "DOSE:" + d.getId())));

        // Ocorrências
        List<Ocorrencia> ocorrencias = ocorrenciaRepository.findByPacienteIdOrderByCriadoEmDesc(paciente.getId()).stream()
                .filter(o -> !o.getCriadoEm().isBefore(inicio) && o.getCriadoEm().isBefore(fim))
                .toList();
        for (Ocorrencia o : ocorrencias) {
            frases.add(new Frase((o.getGravidade() == GravidadeOcorrencia.ALTA ? "Atenção: " : "")
                    + "ocorrência de " + o.getTipo().name().toLowerCase().replace('_', ' ') + " às " + HORA.format(o.getCriadoEm())
                    + (o.getDescricao() != null ? " — " + o.getDescricao() : "") + ".", "OCORRENCIA", "OCORRENCIA:" + o.getId()));
        }
        if (ocorrencias.isEmpty()) {
            frases.add(new Frase("Nenhuma ocorrência registrada.", "OCORRENCIA", null));
        }

        // Sinais fora da faixa
        for (SinalVital s : sinalRepository.findByPacienteIdAndMedidoEmAfterOrderByMedidoEmAsc(paciente.getId(), inicio)) {
            if (s.getMedidoEm().isBefore(fim) && s.isForaDaFaixa()) {
                frases.add(new Frase(s.getTipo().rotulo() + " fora da faixa às " + HORA.format(s.getMedidoEm()) + ": "
                        + s.getTipo().formatar(s.getValor(), s.getValor2()) + ".", "SINAL", "SINAL:" + s.getId()));
            }
        }

        // Turnos e rotina
        List<Turno> turnos = turnoRepository.findByPacienteIdOrderByInicioDesc(paciente.getId()).stream()
                .filter(t -> t.getInicio().isBefore(fim) && (t.getFim() == null || t.getFim().isAfter(inicio)))
                .toList();
        for (Turno t : turnos) {
            String periodo = HORA.format(t.getInicio()) + (t.getFim() != null ? "–" + HORA.format(t.getFim()) : " (em andamento)");
            String rotina = checklistService.resumoDoTurno(t);
            frases.add(new Frase(t.getCuidador().getNome() + " cuidou das " + periodo + "."
                    + (rotina != null ? " " + rotina : "")
                    + (t.getPassagemPendencias() != null ? " Pendência: " + t.getPassagemPendencias() + "." : ""),
                    "TURNO", "TURNO:" + t.getId()));
        }

        // Check-in
        if (paciente.isCheckinAtivo()) {
            checkinRepository.findByPacienteIdAndData(paciente.getId(), data)
                    .filter(c -> c.getRespondidoEm() != null)
                    .ifPresentOrElse(
                            c -> frases.add(new Frase("Confirmou que estava bem às " + HORA.format(c.getRespondidoEm()) + ".",
                                    "CHECKIN", "CHECKIN:" + c.getId())),
                            () -> frases.add(new Frase("Não respondeu o check-in de hoje.", "CHECKIN", null)));
        }

        return new ResumoDia(data, paciente.getNome(), frases);
    }

    /** Doses previstas de um medicamento num dia, só as que já passaram e posteriores ao cadastro. */
    private static int dosesEsperadas(Medicamento medicamento, LocalDate dia, Instant agora) {
        int total = 0;
        for (LocalTime horario : medicamento.getHorarios()) {
            Instant previsto = dia.atTime(horario).atZone(ZONA).toInstant();
            if (!previsto.isAfter(agora) && !previsto.isBefore(medicamento.getCriadoEm())) {
                total++;
            }
        }
        return total;
    }
}
