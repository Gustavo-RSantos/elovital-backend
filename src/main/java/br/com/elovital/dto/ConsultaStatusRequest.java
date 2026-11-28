package br.com.elovital.dto;

import br.com.elovital.model.enums.StatusConsulta;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Aceita REALIZADA, CANCELADA ou FALTEI (remarcar tem rota própria). */
public record ConsultaStatusRequest(
        @NotNull StatusConsulta status,
        @Size(max = 4000) String anotacaoPosConsulta
) {
}
