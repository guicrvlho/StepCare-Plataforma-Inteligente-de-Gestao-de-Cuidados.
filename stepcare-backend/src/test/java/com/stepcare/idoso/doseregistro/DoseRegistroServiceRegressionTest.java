package com.stepcare.idoso.doseregistro;

// Regression: ISSUE-016 — dose prevista antes do cadastro do medicamento aparecia como "Atrasada"
// Found by /qa on 2026-10-07
// Report: .gstack/qa-reports/qa-report-localhost-2026-10-07.md

import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.idoso.doseregistro.dto.DosePendenteResponse;
import com.stepcare.idoso.medicamento.Medicamento;
import com.stepcare.idoso.medicamento.MedicamentoRepository;
import com.stepcare.core.usuario.RolePrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoseRegistroServiceRegressionTest {

    @Mock
    private DoseRegistroRepository doseRegistroRepository;
    @Mock
    private MedicamentoRepository medicamentoRepository;
    @Mock
    private PacienteAccessService pacienteAccessService;

    @InjectMocks
    private DoseRegistroService service;

    private final UUID pacienteId = UUID.randomUUID();
    private final AuthenticatedUser responsavel =
            new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), RolePrincipal.RESPONSAVEL);
    private final ZoneId zona = ZoneId.systemDefault();

    private Medicamento medicamentoCriadoEm(Instant criadoEm) {
        Medicamento medicamento = new Medicamento();
        medicamento.setId(UUID.randomUUID());
        medicamento.setNome("Losartana");
        medicamento.setHorarios(new ArrayList<>(List.of(LocalTime.of(8, 0), LocalTime.of(20, 0))));
        ReflectionTestUtils.setField(medicamento, "criadoEm", criadoEm);
        return medicamento;
    }

    private List<DosePendenteResponse> pendentesCom(Medicamento medicamento) {
        when(medicamentoRepository.findByPacienteIdAndAtivoTrue(pacienteId)).thenReturn(List.of(medicamento));
        when(doseRegistroRepository.findByPacienteEPeriodo(eq(pacienteId), any(), any())).thenReturn(List.of());
        return service.listarPendentesHoje(responsavel, pacienteId);
    }

    @Test
    void ignoraDosesPrevistasAntesDoCadastroDoMedicamento() {
        Instant fimDeHoje = LocalDate.now(zona).atTime(23, 59, 59).atZone(zona).toInstant();

        List<DosePendenteResponse> pendentes = pendentesCom(medicamentoCriadoEm(fimDeHoje));

        assertThat(pendentes).isEmpty();
    }

    @Test
    void mantemDosesDeHojeDeMedicamentoCadastradoAntes() {
        Instant ontem = LocalDate.now(zona).minusDays(1).atStartOfDay(zona).toInstant();

        List<DosePendenteResponse> pendentes = pendentesCom(medicamentoCriadoEm(ontem));

        assertThat(pendentes).extracting(DosePendenteResponse::horarioPrevisto).containsExactly(
                LocalDate.now(zona).atTime(8, 0).atZone(zona).toInstant(),
                LocalDate.now(zona).atTime(20, 0).atZone(zona).toInstant());
    }
}
