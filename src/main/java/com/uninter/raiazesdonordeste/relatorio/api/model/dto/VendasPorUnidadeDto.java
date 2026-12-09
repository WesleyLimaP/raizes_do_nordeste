package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.math.BigDecimal;
public record VendasPorUnidadeDto(Long unidadeId, String unidade, long pedidos, BigDecimal totalLiquido) {}
