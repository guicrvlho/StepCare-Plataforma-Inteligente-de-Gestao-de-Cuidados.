package com.stepcare.core.paciente;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.exception.ResourceNotFoundException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.cuidadorpaciente.CuidadorPacienteRepository;
import com.stepcare.core.familia.Familia;
import com.stepcare.core.usuario.RolePrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PacienteAccessServiceTest {

    @Mock private PacienteRepository pacienteRepository;
    @Mock private CuidadorPacienteRepository cuidadorPacienteRepository;

    @InjectMocks
    private PacienteAccessService pacienteAccessService;

    private Paciente paciente;
    private Familia familiaDoPaciente;

    @BeforeEach
    void setUp() {
        familiaDoPaciente = new Familia();
        familiaDoPaciente.setId(UUID.randomUUID());

        paciente = new Paciente();
        paciente.setId(UUID.randomUUID());
        paciente.setFamilia(familiaDoPaciente);

        // lenient: o teste de "paciente inexistente" sobrescreve o find com outro id e não usa este stub.
        lenient().when(pacienteRepository.findById(paciente.getId())).thenReturn(Optional.of(paciente));
    }

    @Test
    void deveLancarNotFound_quandoPacienteNaoExiste() {
        UUID idInexistente = UUID.randomUUID();
        when(pacienteRepository.findById(idInexistente)).thenReturn(Optional.empty());
        AuthenticatedUser usuario = new AuthenticatedUser(UUID.randomUUID(), familiaDoPaciente.getId(), RolePrincipal.RESPONSAVEL);

        assertThrows(ResourceNotFoundException.class,
                () -> pacienteAccessService.carregarComAcesso(usuario, idInexistente));
    }

    @Test
    void devePermitir_quandoResponsavelEDaMesmaFamilia() {
        AuthenticatedUser usuario = new AuthenticatedUser(UUID.randomUUID(), familiaDoPaciente.getId(), RolePrincipal.RESPONSAVEL);

        Paciente resultado = pacienteAccessService.carregarComAcesso(usuario, paciente.getId());

        assertEquals(paciente.getId(), resultado.getId());
    }

    @Test
    void deveNegar_quandoResponsavelDeOutraFamilia() {
        AuthenticatedUser usuario = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), RolePrincipal.RESPONSAVEL);

        assertThrows(AccessDeniedTenantException.class,
                () -> pacienteAccessService.carregarComAcesso(usuario, paciente.getId()));
    }

    @Test
    void devePermitir_quandoCuidadorTemVinculoAtivo() {
        UUID cuidadorId = UUID.randomUUID();
        AuthenticatedUser usuario = new AuthenticatedUser(cuidadorId, null, RolePrincipal.CUIDADOR);
        when(cuidadorPacienteRepository.existsByCuidadorIdAndPacienteIdAndAtivoTrue(cuidadorId, paciente.getId()))
                .thenReturn(true);

        Paciente resultado = pacienteAccessService.carregarComAcesso(usuario, paciente.getId());

        assertEquals(paciente.getId(), resultado.getId());
    }

    @Test
    void deveNegar_quandoCuidadorSemVinculoAtivo() {
        UUID cuidadorId = UUID.randomUUID();
        AuthenticatedUser usuario = new AuthenticatedUser(cuidadorId, null, RolePrincipal.CUIDADOR);
        when(cuidadorPacienteRepository.existsByCuidadorIdAndPacienteIdAndAtivoTrue(cuidadorId, paciente.getId()))
                .thenReturn(false);

        assertThrows(AccessDeniedTenantException.class,
                () -> pacienteAccessService.carregarComAcesso(usuario, paciente.getId()));
    }
}
