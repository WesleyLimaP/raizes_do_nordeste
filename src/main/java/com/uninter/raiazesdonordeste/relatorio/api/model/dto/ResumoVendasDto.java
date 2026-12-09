package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.math.BigDecimal;
public record ResumoVendasDto(BigDecimal totalBruto, BigDecimal descontos, BigDecimal totalLiquido, long pedidos, BigDecimal ticketMedio, long itensVendidos) {}
