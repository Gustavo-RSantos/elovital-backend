package br.com.elovital.dto;

import br.com.elovital.model.enums.StatusConsulta;

import java.time.Instant;
import java.util.List;

public record ConsultaResponse(
        Long id,
        Long idosoId,
        String especialidade,
        String medicoNome,
        Instant dataHora,
        String localAtendimento,
        String preparo,
        String observacoes,
        StatusConsulta status,
        String anotacaoPosConsulta,
        Long consultaOrigemId,
        List<Integer> lembretesMinutos
) {
}
