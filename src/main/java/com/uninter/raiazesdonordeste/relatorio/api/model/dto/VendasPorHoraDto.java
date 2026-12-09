package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.math.BigDecimal;
public record VendasPorHoraDto(int hora, long pedidos, BigDecimal totalLiquido) {}
