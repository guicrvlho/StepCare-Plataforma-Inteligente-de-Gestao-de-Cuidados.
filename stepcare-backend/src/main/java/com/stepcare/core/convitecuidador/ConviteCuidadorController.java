package com.stepcare.core.convitecuidador;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.convitecuidador.dto.AceitarConviteRequest;
import com.stepcare.core.convitecuidador.dto.AutoCadastroCuidadorRequest;
import com.stepcare.core.convitecuidador.dto.ConviteResponse;
import com.stepcare.core.convitecuidador.dto.CriarConviteRequest;
import com.stepcare.core.convitecuidador.dto.CriarCuidadorRequest;
import com.stepcare.core.usuario.dto.UsuarioResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cuidadores")
public class ConviteCuidadorController {

    private final ConviteCuidadorService conviteCuidadorService;
    private final CurrentUserProvider currentUserProvider;

    public ConviteCuidadorController(ConviteCuidadorService conviteCuidadorService, CurrentUserProvider currentUserProvider) {
        this.conviteCuidadorService = conviteCuidadorService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> criarCuidador(@Valid @RequestBody CriarCuidadorRequest request) {
        UsuarioResponse response = conviteCuidadorService.criarCuidador(currentUserProvider.getCurrentUser(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/auto-cadastro")
    public ResponseEntity<UsuarioResponse> autoCadastrar(@Valid @RequestBody AutoCadastroCuidadorRequest request) {
        UsuarioResponse response = conviteCuidadorService.autoCadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/convites")
    public ResponseEntity<ConviteResponse> convidar(@Valid @RequestBody CriarConviteRequest request) {
        ConviteResponse response = conviteCuidadorService.convidar(currentUserProvider.getCurrentUser(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/convites/{token}/aceitar")
    public ResponseEntity<UsuarioResponse> aceitar(@PathVariable String token, @Valid @RequestBody AceitarConviteRequest request) {
        UsuarioResponse response = conviteCuidadorService.aceitar(token, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/convites")
    public List<ConviteResponse> listarConvites() {
        return conviteCuidadorService.listar(currentUserProvider.getCurrentUser());
    }

    @GetMapping
    public List<UsuarioResponse> listarCuidadores() {
        return conviteCuidadorService.listarCuidadoresDaFamilia(currentUserProvider.getCurrentUser());
    }
}
