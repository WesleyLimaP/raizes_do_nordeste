package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.math.BigDecimal;
public record RelatorioFidelidadeDto(long clientesFidelidade, long pedidosComDescontoFidelidade, BigDecimal descontosFidelidade, long pontosCreditados) {}
