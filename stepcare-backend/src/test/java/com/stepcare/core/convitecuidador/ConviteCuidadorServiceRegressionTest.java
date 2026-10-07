package com.stepcare.core.convitecuidador;

// Regression: ISSUE-007 — cuidador auto-cadastrado (sem familia) nunca podia ser vinculado
// Found by /qa on 2026-10-07
// Report: .gstack/qa-reports/qa-report-localhost-2026-10-07.md

import com.stepcare.common.security.AuthenticatedUser;
import com.stepcare.core.convitecuidador.dto.CriarCuidadorRequest;
import com.stepcare.core.cuidadorpaciente.CuidadorPacienteService;
import com.stepcare.core.familia.Familia;
import com.stepcare.core.familia.FamiliaRepository;
import com.stepcare.core.usuario.RolePrincipal;
import com.stepcare.core.usuario.Usuario;
import com.stepcare.core.usuario.UsuarioRepository;
import com.stepcare.core.usuario.dto.UsuarioResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConviteCuidadorServiceRegressionTest {

    private static final String EMAIL = "avulso@stepcare.local";

    @Mock
    private ConviteCuidadorRepository conviteCuidadorRepository;
    @Mock
    private FamiliaRepository familiaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private CuidadorPacienteService cuidadorPacienteService;

    @InjectMocks
    private ConviteCuidadorService service;

    private final UUID familiaId = UUID.randomUUID();
    private final AuthenticatedUser responsavel =
            new AuthenticatedUser(UUID.randomUUID(), familiaId, RolePrincipal.RESPONSAVEL);

    private Usuario contaExistente(RolePrincipal role, Familia familia) {
        Usuario usuario = new Usuario();
        usuario.setNome("Cuidador Avulso");
        usuario.setEmail(EMAIL);
        usuario.setRolePrincipal(role);
        usuario.setSenhaHash("hash-original");
        usuario.setFamilia(familia);
        return usuario;
    }

    private CriarCuidadorRequest pedido() {
        return new CriarCuidadorRequest("Nome digitado pelo responsavel", EMAIL, "senha-ignorada", null, null);
    }

    @Test
    void vinculaCuidadorAutoCadastradoSemFamiliaMantendoNomeESenha() {
        Familia familia = new Familia();
        familia.setId(familiaId);
        Usuario existente = contaExistente(RolePrincipal.CUIDADOR, null);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existente));
        when(familiaRepository.getReferenceById(familiaId)).thenReturn(familia);

        UsuarioResponse resposta = service.criarCuidador(responsavel, pedido());

        assertThat(resposta.familiaId()).isEqualTo(familiaId);
        assertThat(existente.getFamilia()).isSameAs(familia);
        assertThat(existente.getNome()).isEqualTo("Cuidador Avulso");
        assertThat(existente.getSenhaHash()).isEqualTo("hash-original");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void recusaCuidadorQueJaPertenceAOutraFamilia() {
        Familia outra = new Familia();
        outra.setId(UUID.randomUUID());
        Usuario existente = contaExistente(RolePrincipal.CUIDADOR, outra);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.criarCuidador(responsavel, pedido()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("outra família");
        assertThat(existente.getFamilia()).isSameAs(outra);
    }

    @Test
    void recusaEmailDeContaQueNaoEDeCuidador() {
        Usuario existente = contaExistente(RolePrincipal.RESPONSAVEL, null);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.criarCuidador(responsavel, pedido()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("não é de cuidador");
        assertThat(existente.getFamilia()).isNull();
    }
}
