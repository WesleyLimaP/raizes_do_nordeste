package com.uninter.raiazesdonordeste.fidelidade.domain.model;

import java.math.BigDecimal;

public enum ClasseFidelidade {
    SEM_CLASSE(0, BigDecimal.ZERO), PRATA(50, new BigDecimal("0.05")), OURO(100, new BigDecimal("0.10"));
    private final long minimo;
    private final BigDecimal desconto;
    ClasseFidelidade(long minimo, BigDecimal desconto) { this.minimo = minimo; this.desconto = desconto; }
    public long getMinimo() { return minimo; }
    public BigDecimal getDesconto() { return desconto; }
    public boolean atende(ClasseFidelidade minima) { return ordinal() >= minima.ordinal(); }
    public static ClasseFidelidade porPontos(long pontos) {
        if (pontos >= 100) return OURO;
        if (pontos >= 50) return PRATA;
        return SEM_CLASSE;
    }
}
