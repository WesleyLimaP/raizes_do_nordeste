package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.math.BigDecimal;
public record VendasPorCategoriaDto(String categoria, long quantidade, BigDecimal faturamento) {}
