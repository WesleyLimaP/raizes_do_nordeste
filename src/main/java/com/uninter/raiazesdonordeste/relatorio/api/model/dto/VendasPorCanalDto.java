package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.math.BigDecimal;
public record VendasPorCanalDto(String canal, long pedidos, BigDecimal totalLiquido) {}
