package br.com.elovital.dto;

import java.time.Instant;

public record AguaRegistroResponse(
        Long id,
        Long idosoId,
        Instant dataHora,
        Integer quantidadeMl,
        Long lembreteAguaId
) {
}
