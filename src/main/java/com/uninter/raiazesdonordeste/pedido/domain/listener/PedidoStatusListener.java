package com.uninter.raiazesdonordeste.pedido.domain.listener;

import com.uninter.raiazesdonordeste.pedido.domain.events.*;
import com.uninter.raiazesdonordeste.pedido.domain.model.Pedido;
import com.uninter.raiazesdonordeste.pedido.domain.model.StatusPedido;
import com.uninter.raiazesdonordeste.pedido.domain.repository.PedidoRepository;
import com.uninter.raiazesdonordeste.pedido.exceptions.PedidoNotFoundException;
import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PedidoStatusListener {
    private final PedidoRepository pedidoRepository;
    private final ApplicationEventPublisher eventPublisher;

    public PedidoStatusListener(PedidoRepository pedidoRepository, ApplicationEventPublisher eventPublisher) {
        this.pedidoRepository = pedidoRepository;
        this.eventPublisher = eventPublisher;
    }

    @EventListener @Transactional
    public void aoAguardarPagamento(PedidoAguardandoPagamentoEvent event) { alterar(event.pedidoId(), StatusPedido.AGUARDANDO_PAGAMENTO, "MANUAL", null); }
    @EventListener @Transactional
    public void aoConfirmar(PedidoConfirmadoEvent event) { alterar(event.pedidoId(), StatusPedido.CONFIRMADO, event.origem(), null); }
    @EventListener @Transactional
    public void aoIniciarPreparo(PedidoEmPreparoEvent event) { alterar(event.pedidoId(), StatusPedido.EM_PREPARO, "MANUAL", null); }
    @EventListener @Transactional
    public void aoFicarPronto(PedidoProntoEvent event) { alterar(event.pedidoId(), StatusPedido.PRONTO, "MANUAL", null); }
    @EventListener @Transactional
    public void aoEntregar(PedidoEntregueEvent event) { alterar(event.pedidoId(), StatusPedido.ENTREGUE, "MANUAL", null); }
    @EventListener @Transactional
    public void aoCancelar(PedidoCanceladoEvent event) { alterar(event.pedidoId(), StatusPedido.CANCELADO, event.origem(), event.motivo()); }
    @EventListener @Transactional
    public void aoEstornar(PedidoEstornadoEvent event) { alterar(event.pedidoId(), StatusPedido.ESTORNADO, event.origem(), event.motivo()); }

    private void alterar(Long pedidoId, StatusPedido novoStatus, String origem, String motivo) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new PedidoNotFoundException("Pedido nao encontrado com id: " + pedidoId));
        StatusPedido statusAnterior = pedido.getStatus();
        pedido.alterarStatus(novoStatus);
        if (novoStatus == StatusPedido.ENTREGUE) {
            pedido.setDataHoraEntrega(java.time.LocalDateTime.now());
        }
        pedidoRepository.save(pedido);

        if ("MANUAL".equalsIgnoreCase(origem)) {
            String detalhes = "pedidoId=" + pedidoId
                    + ", clienteId=" + pedido.getClienteId()
                    + ", unidadeId=" + pedido.getUnidadeId()
                    + ", statusAnterior=" + statusAnterior
                    + ", statusNovo=" + novoStatus
                    + (motivo == null ? "" : ", motivo=" + motivo);
            eventPublisher.publishEvent(new AuditoriaEvent(
                    novoStatus == StatusPedido.CANCELADO ? "PEDIDO_CANCELADO" : (novoStatus == StatusPedido.ESTORNADO ? "PEDIDO_ESTORNADO" : "PEDIDO_STATUS_ALTERADO"),
                    "Pedido", detalhes, null));
        }
    }
}
