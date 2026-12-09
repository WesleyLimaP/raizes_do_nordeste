package com.uninter.raiazesdonordeste.estoque.domain.listener;

import com.uninter.raiazesdonordeste.cardapio.domain.events.CardapioItemCriadoEvent;
import com.uninter.raiazesdonordeste.pedido.domain.events.PedidoConfirmadoEvent;
import com.uninter.raiazesdonordeste.pedido.domain.model.ItemPedido;
import com.uninter.raiazesdonordeste.pedido.domain.model.Pedido;
import com.uninter.raiazesdonordeste.pedido.domain.repository.PedidoRepository;
import com.uninter.raiazesdonordeste.estoque.domain.service.EstoqueService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EstoqueListener {
    private final EstoqueService estoqueService;
    private final PedidoRepository pedidoRepository;

    public EstoqueListener(EstoqueService estoqueService, PedidoRepository pedidoRepository) {
        this.estoqueService = estoqueService;
        this.pedidoRepository = pedidoRepository;
    }

    @EventListener
    public void criarEstoque(CardapioItemCriadoEvent event) {
        estoqueService.criarEstoque(event.unidadeId(), event.produtoId());
    }

    @EventListener
    @Transactional
    public void baixarEstoque(PedidoConfirmadoEvent event) {
        Pedido pedido = pedidoRepository.findById(event.pedidoId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Pedido nao encontrado para baixa de estoque: " + event.pedidoId()));

        for (ItemPedido item : pedidoRepository.findItemsByPedidoId(pedido.getId())) {
            estoqueService.baixarQuantidade(
                    pedido.getUnidadeId(),
                    item.getProduto().getId(),
                    item.getQuantidade(),
                    pedido.getId(),
                    "PEDIDO_CONFIRMADO");
        }
    }
}
