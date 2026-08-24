package com.stepcare.idoso.doseregistro;

import com.stepcare.common.exception.DoseDuplicadaException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.common.storage.FileStorageService;
import com.stepcare.core.familia.Familia;
import com.stepcare.core.notificacao.NotificacaoService;
import com.stepcare.core.notificacao.TipoNotificacao;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.turno.Turno;
import com.stepcare.core.turno.TurnoRepository;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import com.stepcare.idoso.doseregistro.dto.CriarDoseRequest;
import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamento;
import com.stepcare.idoso.estoquemedicamento.EstoqueMedicamentoRepository;
import com.stepcare.idoso.medicamento.Medicamento;
import com.stepcare.idoso.medicamento.MedicamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoseRegistroServiceTest {

    @Mock private DoseRegistroRepository doseRegistroRepository;
    @Mock private MedicamentoRepository medicamentoRepository;
    @Mock private EstoqueMedicamentoRepository estoqueMedicamentoRepository;
    @Mock private TurnoRepository turnoRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PacienteAccessService pacienteAccessService;
    @Mock private NotificacaoService notificacaoService;
    @Mock private FileStorageService fileStorageService;

    @InjectMocks
    private DoseRegistroService doseRegistroService;

    private Paciente paciente;
    private Familia familia;
    private Medicamento medicamento;
    private Turno turno;
    private Usuario cuidador;
    private AuthenticatedUser usuarioAtual;

    @BeforeEach
    void setUp() {
        familia = new Familia();
        familia.setId(UUID.randomUUID());
        familia.setNome("Família Teste");

        paciente = new Paciente();
        paciente.setId(UUID.randomUUID());
        paciente.setFamilia(familia);
        paciente.setNome("Paciente Teste");

        medicamento = new Medicamento();
        medicamento.setId(UUID.randomUUID());
        medicamento.setPaciente(paciente);
        medicamento.setNome("Losartana");
        medicamento.setExigeFoto(false);

        turno = new Turno();
        turno.setId(UUID.randomUUID());
        turno.setPaciente(paciente);

        cuidador = new Usuario();
        cuidador.setId(UUID.randomUUID());
        cuidador.setNome("Cuidador Teste");
        cuidador.setRolePrincipal(RolePrincipal.CUIDADOR);

        usuarioAtual = new AuthenticatedUser(cuidador.getId(), familia.getId(), RolePrincipal.CUIDADOR);

        // Chamados incondicionalmente no início de registrar(), por isso ficam no setUp comum.
        when(medicamentoRepository.findById(medicamento.getId())).thenReturn(Optional.of(medicamento));
        when(pacienteAccessService.carregarComAcesso(usuarioAtual, paciente.getId())).thenReturn(paciente);
        when(turnoRepository.findById(turno.getId())).thenReturn(Optional.of(turno));
    }

    @Test
    void registrar_deveLancarDoseDuplicada_quandoJaExisteConfirmacaoOkParaMesmoHorario() {
        Instant horario = Instant.now();
        DoseRegistro doseExistente = new DoseRegistro();
        doseExistente.setStatus(StatusDose.OK);
        when(doseRegistroRepository.findByMedicamentoIdAndHorarioPrevistoAndStatus(medicamento.getId(), horario, StatusDose.OK))
                .thenReturn(Optional.of(doseExistente));

        CriarDoseRequest request = new CriarDoseRequest(medicamento.getId(), turno.getId(), horario, StatusDose.OK);

        assertThrows(DoseDuplicadaException.class, () -> doseRegistroService.registrar(usuarioAtual, request, null));
        verify(doseRegistroRepository, never()).save(any());
    }

    @Test
    void registrar_deveLancarIllegalArgument_quandoExigeFotoENaoEnviaFoto() {
        medicamento.setExigeFoto(true);
        Instant horario = Instant.now();
        when(doseRegistroRepository.findByMedicamentoIdAndHorarioPrevistoAndStatus(medicamento.getId(), horario, StatusDose.OK))
                .thenReturn(Optional.empty());

        CriarDoseRequest request = new CriarDoseRequest(medicamento.getId(), turno.getId(), horario, StatusDose.OK);

        assertThrows(IllegalArgumentException.class, () -> doseRegistroService.registrar(usuarioAtual, request, null));
        verify(doseRegistroRepository, never()).save(any());
    }

    @Test
    void registrar_deveDecrementarEstoqueEAlertar_quandoConfirmacaoDeixaEstoqueNaMargem() {
        EstoqueMedicamento estoque = new EstoqueMedicamento();
        estoque.setId(UUID.randomUUID());
        estoque.setMedicamento(medicamento);
        estoque.setQuantidadeAtual(4); // após decrementar vira 3, igual à mínima -> deve alertar
        estoque.setQuantidadeMinimaAlerta(3);
        estoque.setUnidade("comprimido");

        Instant horario = Instant.now();
        when(doseRegistroRepository.findByMedicamentoIdAndHorarioPrevistoAndStatus(medicamento.getId(), horario, StatusDose.OK))
                .thenReturn(Optional.empty());
        when(estoqueMedicamentoRepository.findByMedicamentoId(medicamento.getId())).thenReturn(Optional.of(estoque));
        when(usuarioRepository.getReferenceById(cuidador.getId())).thenReturn(cuidador);
        when(doseRegistroRepository.save(any(DoseRegistro.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CriarDoseRequest request = new CriarDoseRequest(medicamento.getId(), turno.getId(), horario, StatusDose.OK);

        doseRegistroService.registrar(usuarioAtual, request, null);

        assertEquals(3, estoque.getQuantidadeAtual());
        verify(notificacaoService).notificarResponsaveis(eq(familia.getId()), eq(TipoNotificacao.ESTOQUE_BAIXO),
                anyString(), anyString(), anyString());
        verify(notificacaoService).notificarResponsaveis(eq(familia.getId()), eq(TipoNotificacao.DOSE_REGISTRADA),
                anyString(), anyString(), anyString());
    }

    @Test
    void registrar_naoDeveConsumirEstoque_quandoStatusPulado() {
        when(usuarioRepository.getReferenceById(cuidador.getId())).thenReturn(cuidador);
        when(doseRegistroRepository.save(any(DoseRegistro.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CriarDoseRequest request = new CriarDoseRequest(medicamento.getId(), turno.getId(), Instant.now(), StatusDose.PULADO);

        doseRegistroService.registrar(usuarioAtual, request, null);

        verify(estoqueMedicamentoRepository, never()).findByMedicamentoId(any());
        verify(doseRegistroRepository, never()).findByMedicamentoIdAndHorarioPrevistoAndStatus(any(), any(), any());
        verify(notificacaoService).notificarResponsaveis(eq(familia.getId()), eq(TipoNotificacao.DOSE_REGISTRADA),
                anyString(), anyString(), anyString());
    }

    @Test
    void registrar_deveLancarIllegalArgument_quandoTurnoNaoPertenceAoPaciente() {
        Paciente outroPaciente = new Paciente();
        outroPaciente.setId(UUID.randomUUID());
        Familia outraFamilia = new Familia();
        outraFamilia.setId(UUID.randomUUID());
        outroPaciente.setFamilia(outraFamilia);
        turno.setPaciente(outroPaciente);

        CriarDoseRequest request = new CriarDoseRequest(medicamento.getId(), turno.getId(), Instant.now(), StatusDose.OK);

        assertThrows(IllegalArgumentException.class, () -> doseRegistroService.registrar(usuarioAtual, request, null));
    }
}
