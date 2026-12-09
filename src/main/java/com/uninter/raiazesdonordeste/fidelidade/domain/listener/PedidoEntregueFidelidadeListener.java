package com.uninter.raiazesdonordeste.fidelidade.domain.listener;

import com.uninter.raiazesdonordeste.fidelidade.domain.model.ClasseFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.ContaFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.MovimentoPontos;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.TipoMovimentoPontos;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.ContaFidelidadeRepository;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.MovimentoPontosRepository;
import com.uninter.raiazesdonordeste.pedido.domain.events.PedidoEntregueEvent;
import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.Date;

@Component
public class PedidoEntregueFidelidadeListener {
    private final ContaFidelidadeRepository contas;
    private final MovimentoPontosRepository movimentos;
    private final ApplicationEventPublisher publisher;

    public PedidoEntregueFidelidadeListener(ContaFidelidadeRepository contas, MovimentoPontosRepository movimentos,
                                            ApplicationEventPublisher publisher) {
        this.contas = contas; this.movimentos = movimentos; this.publisher = publisher;
    }

    @EventListener
    @Transactional
    public void aoEntregar(PedidoEntregueEvent event) {
        if (event.clienteId() == null || movimentos.existsByPedidoIdAndTipo(event.pedidoId(), TipoMovimentoPontos.CREDITO)) return;

        ContaFidelidade conta = contas.findByClienteId(event.clienteId()).orElseGet(() -> {
            ContaFidelidade nova = new ContaFidelidade();
            nova.setClienteId(event.clienteId());
            nova.setPontosAcumulados(0L);
            nova.setUltimaCompraEm(event.entregueEm().toLocalDate());
            return contas.save(nova);
        });

        LocalDate hoje = event.entregueEm().toLocalDate();
        if (conta.getPontosAcumulados() < 50 && conta.getUltimaCompraEm() != null
                && !conta.getUltimaCompraEm().plusMonths(4).isAfter(hoje)) {
            long expirados = conta.getPontosAcumulados();
            if (expirados > 0) {
                movimento(conta, TipoMovimentoPontos.EXPIRACAO, expirados, null);
                conta.setPontosAcumulados(0L);
                publisher.publishEvent(new AuditoriaEvent("PONTOS_EXPIRADOS", "ContaFidelidade",
                        "clienteId=" + event.clienteId() + ", quantidade=" + expirados, null));
            }
        }

        ClasseFidelidade antes = ClasseFidelidade.porPontos(conta.getPontosAcumulados());
        if (conta.getPontosAcumulados() < 100) {
            conta.setPontosAcumulados(conta.getPontosAcumulados() + 1);
            movimento(conta, TipoMovimentoPontos.CREDITO, 1L, event.pedidoId());
        }
        conta.setUltimaCompraEm(hoje);
        contas.save(conta);

        ClasseFidelidade depois = ClasseFidelidade.porPontos(conta.getPontosAcumulados());
        if (depois != antes) {
            publisher.publishEvent(new AuditoriaEvent("CLASSE_ALCANCADA", "ContaFidelidade",
                    "clienteId=" + event.clienteId() + ", classe=" + depois, null));
        }
    }

    private void movimento(ContaFidelidade conta, TipoMovimentoPontos tipo, long quantidade, Long pedidoId) {
        MovimentoPontos movimento = new MovimentoPontos();
        movimento.setContaFidelidadeId(conta.getId());
        movimento.setTipo(tipo);
        movimento.setQuantidade(quantidade);
        movimento.setPedidoId(pedidoId);
        movimento.setOrigem(tipo.name());
        movimento.setDataHora(new Date());
        movimentos.save(movimento);
    }
}
