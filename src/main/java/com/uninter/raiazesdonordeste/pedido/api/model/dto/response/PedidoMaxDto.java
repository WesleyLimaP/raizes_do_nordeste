package com.uninter.raiazesdonordeste.pedido.api.model.dto.response;

import com.uninter.raiazesdonordeste.pedido.domain.model.Canal;
import com.uninter.raiazesdonordeste.pedido.domain.model.StatusPedido;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.OrigemDesconto;

public record PedidoMaxDto(
        Long id,
        Canal canal,
        StatusPedido status,
        LocalDate dataHora,
        Long clienteId,
        Long unidadeId,
        BigDecimal valorTotal,
        BigDecimal subtotal,
        BigDecimal percentualDesconto,
        BigDecimal valorDesconto,
        OrigemDesconto origemDesconto,
        Long campanhaFidelidadeId,
        LocalDateTime dataHoraEntrega
) {
}
