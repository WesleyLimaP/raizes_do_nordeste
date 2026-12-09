package com.uninter.raiazesdonordeste.pedido.domain.model;

import com.uninter.raiazesdonordeste.pedido.domain.events.*;
import jakarta.persistence.*;
import lombok.Data;
import org.springframework.context.ApplicationEventPublisher;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "tb_pedido")
public class Pedido {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING) private Canal canal;
    @Enumerated(EnumType.STRING) private StatusPedido status;
    private LocalDate dataHora;
    private Long clienteId;
    private Long unidadeId;
    private LocalDateTime dataHoraEntrega;
    private BigDecimal subtotal;
    private BigDecimal percentualDesconto;
    private BigDecimal valorDesconto;
    private BigDecimal valorTotal;
    @Enumerated(EnumType.STRING) private com.uninter.raiazesdonordeste.fidelidade.domain.model.OrigemDesconto origemDesconto;
    private Long campanhaFidelidadeId;
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPedido> items = new ArrayList<>();
    @Transient private ApplicationEventPublisher eventPublisher;

    public void aguardarPagamento() { publicarTransicao(StatusPedido.AGUARDANDO_PAGAMENTO, new PedidoAguardandoPagamentoEvent(id)); }
    public void confirmar() { publicarTransicao(StatusPedido.CONFIRMADO, new PedidoConfirmadoEvent(id, "MANUAL")); }
    public void iniciarPreparo() { publicarTransicao(StatusPedido.EM_PREPARO, new PedidoEmPreparoEvent(id)); }
    public void pronto() { publicarTransicao(StatusPedido.PRONTO, new PedidoProntoEvent(id)); }
    public void cancelar() { cancelar("Nao informado"); }
    public void cancelar(String motivo) {
        publicarTransicao(StatusPedido.CANCELADO,
                new PedidoCanceladoEvent(id, motivo == null || motivo.isBlank() ? "Nao informado" : motivo, "MANUAL"));
    }
    public void estornar(String motivo) {
        publicarTransicao(StatusPedido.ESTORNADO,
                new PedidoEstornadoEvent(id, motivo == null || motivo.isBlank() ? "Pagamento estornado" : motivo, "STRIPE"));
    }
    public void entregar() { publicarTransicao(StatusPedido.ENTREGUE, new PedidoEntregueEvent(id, clienteId, LocalDateTime.now())); }

    @Transient
    public BigDecimal getValorTotalCalculado() {
        return items.stream()
                .map(item -> BigDecimal.valueOf(item.getPrecoUnitario())
                        .multiply(BigDecimal.valueOf(item.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public BigDecimal getValorTotal() {
        return valorTotal != null && valorTotal.signum() > 0 ? valorTotal : getValorTotalCalculado();
    }

    public void alterarStatus(StatusPedido novoStatus) {
        validarTransicao(novoStatus);
        this.status = novoStatus;
    }

    private void publicarTransicao(StatusPedido novoStatus, Object evento) {
        validarTransicao(novoStatus);
        if (eventPublisher == null) throw new IllegalStateException("Publicador de eventos nao configurado");
        eventPublisher.publishEvent(evento);
    }

    private void validarTransicao(StatusPedido novoStatus) {
        if (!StatusPedido.Isnext(status, novoStatus)) {
            throw new IllegalStateException("Transicao de status invalida: " + status + " -> " + novoStatus);
        }
    }
}
