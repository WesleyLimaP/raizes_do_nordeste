package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.time.LocalDate;
import java.math.BigDecimal;
public record EvolucaoVendasDto(LocalDate periodo, long pedidos, BigDecimal totalLiquido) {}
