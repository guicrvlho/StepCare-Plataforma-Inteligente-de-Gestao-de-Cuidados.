package com.stepcare.core.convitecuidador.dto;

import com.stepcare.core.convitecuidador.ConviteCuidador;
import com.stepcare.core.convitecuidador.StatusConvite;

import java.time.Instant;
import java.util.UUID;

public record ConviteResponse(UUID id, String email, String token, StatusConvite status, Instant expiraEm) {

    public static ConviteResponse from(ConviteCuidador convite) {
        return new ConviteResponse(convite.getId(), convite.getEmail(), convite.getToken(), convite.getStatus(), convite.getExpiraEm());
    }
}
