package com.stepcare.core.consentimento;

import com.stepcare.common.exception.AccessDeniedTenantException;
import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.paciente.Paciente;
import com.stepcare.core.paciente.PacienteAccessService;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsentimentoServiceTest {

    @Mock
    private ConsentimentoRepository repository;
    @Mock
    private PacienteAccessService pacienteAccessService;
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ConsentimentoService service;

    private final UUID pacienteId = UUID.randomUUID();

    private AuthenticatedUser usuario(RolePrincipal role) {
        AuthenticatedUser u = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), role);
        Paciente paciente = new Paciente();
        paciente.setId(pacienteId);
        when(pacienteAccessService.carregarComAcesso(u, pacienteId)).thenReturn(paciente);
        Usuario quem = new Usuario();
        quem.setNome("Quem registrou");
        lenient().when(usuarioRepository.getReferenceById(u.usuarioId())).thenReturn(quem);
        lenient().when(repository.findFirstByPacienteIdAndRevogadoEmIsNullOrderByCriadoEmDesc(pacienteId))
                .thenReturn(Optional.empty());
        return u;
    }

    @Test
    void pacienteComLoginSempreConsenteComoTitular() {
        AuthenticatedUser paciente = usuario(RolePrincipal.PACIENTE);

        service.registrar(paciente, pacienteId, Consentimento.Forma.TITULAR_PRESENCIAL);

        ArgumentCaptor<Consentimento> salvo = ArgumentCaptor.forClass(Consentimento.class);
        verify(repository).save(salvo.capture());
        assertThat(salvo.getValue().getForma()).isEqualTo(Consentimento.Forma.TITULAR);
        assertThat(salvo.getValue().getVersaoTermo()).isEqualTo(ConsentimentoService.VERSAO_TERMO);
    }

    @Test
    void responsavelPrecisaDizerComoOConsentimentoFoiColhido() {
        AuthenticatedUser responsavel = usuario(RolePrincipal.RESPONSAVEL);

        assertThatThrownBy(() -> service.registrar(responsavel, pacienteId, Consentimento.Forma.TITULAR))
                .isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void cuidadorNaoRegistraConsentimento() {
        AuthenticatedUser cuidador = usuario(RolePrincipal.CUIDADOR);

        assertThatThrownBy(() -> service.registrar(cuidador, pacienteId, Consentimento.Forma.RESPONSAVEL_LEGAL))
                .isInstanceOf(AccessDeniedTenantException.class);
        verify(repository, never()).save(any());
    }
}
