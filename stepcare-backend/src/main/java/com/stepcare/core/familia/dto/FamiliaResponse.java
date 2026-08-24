package com.stepcare.core.familia.dto;

import com.stepcare.core.familia.Familia;

import java.time.Instant;
import java.util.UUID;

public record FamiliaResponse(UUID id, String nome, String plano, Instant criadoEm) {

    public static FamiliaResponse from(Familia familia) {
        return new FamiliaResponse(familia.getId(), familia.getNome(), familia.getPlano(), familia.getCriadoEm());
    }
}
