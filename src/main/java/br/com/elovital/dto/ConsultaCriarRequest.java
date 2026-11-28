package br.com.elovital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Nova consulta. {@code lembretesMinutos} = antecedência de cada lembrete (ex.: 1440 e 120).
 * {@code consultaOrigemId} = consulta que originou esta (retorno), opcional.
 */
public record ConsultaCriarRequest(
        @NotBlank @Size(max = 100) String especialidade,
        @Size(max = 150) String medicoNome,
        @NotNull Instant dataHora,
        @Size(max = 255) String localAtendimento,
        @Size(max = 1000) String preparo,
        @Size(max = 1000) String observacoes,
        @Size(max = 10) List<@NotNull @Min(0) @Max(43200) Integer> lembretesMinutos,
        Long consultaOrigemId
) {
}
