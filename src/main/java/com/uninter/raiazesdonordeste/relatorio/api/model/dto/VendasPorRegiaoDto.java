package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.math.BigDecimal;
public record VendasPorRegiaoDto(String regiao, long pedidos, BigDecimal totalLiquido) {}
