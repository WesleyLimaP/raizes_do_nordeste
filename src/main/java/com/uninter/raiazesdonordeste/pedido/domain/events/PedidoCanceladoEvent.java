package com.uninter.raiazesdonordeste.pedido.domain.events;

public record PedidoCanceladoEvent(Long pedidoId, String motivo, String origem) {
    public PedidoCanceladoEvent(Long pedidoId) {
        this(pedidoId, "Nao informado", "MANUAL");
    }
}
