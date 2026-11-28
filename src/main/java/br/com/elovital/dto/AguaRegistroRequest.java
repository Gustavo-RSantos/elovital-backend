package br.com.elovital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** Água bebida. {@code dataHora} é opcional (padrão: agora). */
public record AguaRegistroRequest(
        @NotNull @Min(50) @Max(2000) Integer quantidadeMl,
        Instant dataHora
) {
}
