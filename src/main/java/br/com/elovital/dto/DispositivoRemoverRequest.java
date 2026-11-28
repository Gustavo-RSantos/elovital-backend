package br.com.elovital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DispositivoRemoverRequest(
        @NotBlank @Size(max = 512) String token
) {
}
