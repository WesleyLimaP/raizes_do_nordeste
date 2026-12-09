package com.uninter.raiazesdonordeste.pedido.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatusPedidoTest {

    @Test
    void naoDevePermitirCancelarPedidoEntregue() {
        assertFalse(StatusPedido.Isnext(StatusPedido.ENTREGUE, StatusPedido.CANCELADO));
    }

    @Test
    void devePermitirCancelarPedidoAntesDaEntrega() {
        assertTrue(StatusPedido.Isnext(StatusPedido.EM_PREPARO, StatusPedido.CANCELADO));
    }
}
