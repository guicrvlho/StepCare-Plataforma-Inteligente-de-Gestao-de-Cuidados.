package com.stepcare.core.cuidadorpaciente.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record VincularCuidadorRequest(@NotNull UUID cuidadorId) {
}
