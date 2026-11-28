package br.com.elovital.dto;

import br.com.elovital.model.enums.Plataforma;
import br.com.elovital.model.enums.TipoToken;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cadastro do aparelho para receber push. {@code tipoToken} é opcional (padrão FCM). */
public record DispositivoRequest(
        @NotBlank @Size(max = 512) String token,
        TipoToken tipoToken,
        @NotNull Plataforma plataforma
) {
}
