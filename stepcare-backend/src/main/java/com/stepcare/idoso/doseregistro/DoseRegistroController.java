package com.stepcare.idoso.doseregistro;

import com.stepcare.common.security.CurrentUserProvider;
import com.stepcare.idoso.doseregistro.dto.CriarDoseRequest;
import com.stepcare.idoso.doseregistro.dto.DoseResponse;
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
@RequestMapping("/api/doses")
public class DoseRegistroController {

    private final DoseRegistroService doseRegistroService;
    private final CurrentUserProvider currentUserProvider;

    public DoseRegistroController(DoseRegistroService doseRegistroService, CurrentUserProvider currentUserProvider) {
        this.doseRegistroService = doseRegistroService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DoseResponse> registrar(@Valid @RequestPart("dados") CriarDoseRequest request,
                                                    @RequestPart(value = "foto", required = false) MultipartFile foto) {
        DoseResponse response = doseRegistroService.registrar(currentUserProvider.getCurrentUser(), request, foto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<Resource> foto(@PathVariable UUID id) {
        Resource resource = doseRegistroService.carregarFoto(currentUserProvider.getCurrentUser(), id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(resource);
    }
}
