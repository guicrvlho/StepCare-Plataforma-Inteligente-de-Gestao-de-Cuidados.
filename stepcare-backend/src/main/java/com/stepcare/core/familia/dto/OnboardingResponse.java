package com.stepcare.core.familia.dto;

import com.stepcare.core.usuario.dto.UsuarioResponse;

public record OnboardingResponse(FamiliaResponse familia, UsuarioResponse responsavel) {
}
