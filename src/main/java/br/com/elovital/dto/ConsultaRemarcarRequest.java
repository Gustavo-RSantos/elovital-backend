package br.com.elovital.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record ConsultaRemarcarRequest(
        @NotNull Instant dataHora
) {
}
