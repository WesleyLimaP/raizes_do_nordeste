package com.uninter.raiazesdonordeste.estoque.api.model.dto.response;

import com.uninter.raiazesdonordeste.estoque.domain.model.TipoMovimentacaoEstoque;

import java.time.LocalDateTime;

public record EstoqueMovimentacaoResumoDto(
        Long id,
        TipoMovimentacaoEstoque tipo,
        Long estoqueId,
        Long unidadeId,
        Long produtoId,
        Long pedidoId,
        Integer quantidade,
        Integer quantidadeAnterior,
        Integer quantidadePosterior,
        String origem,
        LocalDateTime dataHora
) {}
