package com.uninter.raiazesdonordeste.fidelidade.api.model.dto.response;

import com.uninter.raiazesdonordeste.fidelidade.domain.model.ClasseFidelidade;

import java.time.LocalDate;

public record CampanhaFidelidadeResumoDto(
        Long id,
        String nome,
        String criterioSegmentacao,
        Double desconto,
        ClasseFidelidade classeMinima,
        LocalDate dataInicio,
        LocalDate dataFim,
        boolean ativa,
        Integer idadeMinima,
        Integer idadeMaxima,
        String perfilCliente
) {
}
