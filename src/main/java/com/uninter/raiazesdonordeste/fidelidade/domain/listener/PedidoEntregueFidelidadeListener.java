package com.uninter.raiazesdonordeste.fidelidade.domain.listener;

import com.uninter.raiazesdonordeste.fidelidade.domain.model.*;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.*;
import com.uninter.raiazesdonordeste.pedido.domain.events.PedidoEntregueEvent;
import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Component
public class PedidoEntregueFidelidadeListener {
    private final ContaFidelidadeRepository contas; private final MovimentoPontosRepository movimentos;
    private final ApplicationEventPublisher publisher;
    public PedidoEntregueFidelidadeListener(ContaFidelidadeRepository contas, MovimentoPontosRepository movimentos, ApplicationEventPublisher publisher) {
        this.contas = contas; this.movimentos = movimentos; this.publisher = publisher;
    }
    @EventListener @Transactional
    public void aoEntregar(PedidoEntregueEvent event) {
        if (event.clienteId() == null || movimentos.existsByPedidoIdAndTipo(event.pedidoId(), TipoMovimentoPontos.CREDITO)) return;
        ContaFidelidade conta = contas.findByClienteId(event.clienteId()).orElseGet(() -> {
            ContaFidelidade nova = new ContaFidelidade(); nova.setClienteId(event.clienteId()); nova.setPontosAcumulados(0L); nova.setUltimaCompraEm(LocalDate.now()); return contas.save(nova);
        });
        LocalDate hoje = event.entregueEm().toLocalDate();
        if (conta.getPontosAcumulados() < 50 && conta.getUltimaCompraEm() != null && conta.getUltimaCompraEm().plusMonths(4).isBefore(hoje)) {
            long expirados = conta.getPontosAcumulados();
            if (expirados > 0) { movimento(conta, TipoMovimentoPontos.EXPIRACAO, expirados, null); conta.setPontosAcumulados(0L); publisher.publishEvent(new AuditoriaEvent("PONTOS_EXPIRADOS", "ContaFidelidade", "clienteId=" + event.clienteId() + ", quantidade=" + expirados, null)); }
        }
        ClasseFidelidade antes = ClasseFidelidade.porPontos(conta.getPontosAcumulados());
        if (conta.getPontosAcumulados() < 100) { conta.setPontosAcumulados(conta.getPontosAcumulados() + 1); movimento(conta, TipoMovimentoPontos.CREDITO, 1L, event.pedidoId()); }
        conta.setUltimaCompraEm(hoje); contas.save(conta);
        ClasseFidelidade depois = ClasseFidelidade.porPontos(conta.getPontosAcumulados());
        if (depois != antes) publisher.publishEvent(new AuditoriaEvent("CLASSE_ALCANCADA", "ContaFidelidade", "clienteId=" + event.clienteId() + ", classe=" + depois, null));
    }
    private void movimento(ContaFidelidade c, TipoMovimentoPontos tipo, long quantidade, Long pedidoId) { MovimentoPontos m = new MovimentoPontos(); m.setContaFidelidadeId(c.getId()); m.setTipo(tipo); m.setQuantidade(quantidade); m.setPedidoId(pedidoId); m.setOrigem(tipo.name()); m.setDataHora(new Date()); movimentos.save(m); }
}
