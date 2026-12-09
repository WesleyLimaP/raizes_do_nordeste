package com.uninter.raiazesdonordeste.pedido.domain.events;

public record PedidoConfirmadoEvent(Long pedidoId, String origem) {
    public PedidoConfirmadoEvent(Long pedidoId) {
        this(pedidoId, "MANUAL");
    }
}
