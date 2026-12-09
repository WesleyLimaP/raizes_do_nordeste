package com.uninter.raiazesdonordeste.fidelidade.domain.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ClasseFidelidadeTest {
    @Test void RN04_classeNosLimites() {
        assertEquals(ClasseFidelidade.SEM_CLASSE, ClasseFidelidade.porPontos(0));
        assertEquals(ClasseFidelidade.SEM_CLASSE, ClasseFidelidade.porPontos(49));
        assertEquals(ClasseFidelidade.PRATA, ClasseFidelidade.porPontos(50));
        assertEquals(ClasseFidelidade.PRATA, ClasseFidelidade.porPontos(99));
        assertEquals(ClasseFidelidade.OURO, ClasseFidelidade.porPontos(100));
    }
}
