package com.uninter.raiazesdonordeste.pedido.domain.events;

import java.time.LocalDateTime;
public record PedidoEntregueEvent(Long pedidoId, Long clienteId, LocalDateTime entregueEm) {
    public PedidoEntregueEvent(Long pedidoId) { this(pedidoId, null, LocalDateTime.now()); }

}
