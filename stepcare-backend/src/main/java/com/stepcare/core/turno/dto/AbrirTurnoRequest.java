package com.stepcare.core.turno.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AbrirTurnoRequest(@NotNull UUID pacienteId, String resumoAbertura) {
}
