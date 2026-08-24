package com.stepcare.core.ocorrencia;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.core.ocorrencia.dto.CriarOcorrenciaRequest;
import com.stepcare.core.ocorrencia.dto.OcorrenciaResponse;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/ocorrencias")
public class OcorrenciaController {

    private final OcorrenciaService ocorrenciaService;
    private final CurrentUserProvider currentUserProvider;

    public OcorrenciaController(OcorrenciaService ocorrenciaService, CurrentUserProvider currentUserProvider) {
        this.ocorrenciaService = ocorrenciaService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<OcorrenciaResponse> registrar(@Valid @RequestPart("dados") CriarOcorrenciaRequest request,
                                                          @RequestPart(value = "foto", required = false) MultipartFile foto) {
        OcorrenciaResponse response = ocorrenciaService.registrar(currentUserProvider.getCurrentUser(), request, foto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<Resource> foto(@PathVariable UUID id) {
        Resource resource = ocorrenciaService.carregarFoto(currentUserProvider.getCurrentUser(), id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(resource);
    }
}
