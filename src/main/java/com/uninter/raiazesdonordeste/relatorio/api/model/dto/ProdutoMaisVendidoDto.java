package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.math.BigDecimal;
public record ProdutoMaisVendidoDto(Long produtoId, String produto, String categoria, long quantidade, BigDecimal faturamento) {}
