package com.uninter.raiazesdonordeste.pedido.domain.events;

public record PedidoEstornadoEvent(Long pedidoId, String motivo, String origem) {
    public PedidoEstornadoEvent(Long pedidoId) {
        this(pedidoId, "Pagamento estornado", "STRIPE");
    }
}
