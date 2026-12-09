package com.uninter.raiazesdonordeste.relatorio.api.model.dto;
import java.time.LocalDate;
public record VendasFiltro(LocalDate dataInicio, LocalDate dataFim, Long unidadeId, String regiao, String canal, Long produtoId, String categoria) {}
