package com.uninter.raiazesdonordeste.fidelidade.domain.service;

import com.uninter.raiazesdonordeste.fidelidade.domain.model.ContaFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.MovimentoPontos;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.TipoMovimentoPontos;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.ContaFidelidadeRepository;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.MovimentoPontosRepository;
import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Service
public class FidelidadeEstornoService {
    private final ContaFidelidadeRepository contas;
    private final MovimentoPontosRepository movimentos;
    private final ApplicationEventPublisher publisher;

    public FidelidadeEstornoService(ContaFidelidadeRepository contas,
                                    MovimentoPontosRepository movimentos,
                                    ApplicationEventPublisher publisher) {
        this.contas = contas;
        this.movimentos = movimentos;
        this.publisher = publisher;
    }

    @Transactional
    public void estornarPontosDoPedido(Long pedidoId) {
        if (pedidoId == null || movimentos.existsByPedidoIdAndTipo(pedidoId, TipoMovimentoPontos.ESTORNO)) {
            return;
        }

        MovimentoPontos credito = movimentos
                .findFirstByPedidoIdAndTipo(pedidoId, TipoMovimentoPontos.CREDITO)
                .orElse(null);
        if (credito == null) return;

        ContaFidelidade conta = contas.findById(credito.getContaFidelidadeId()).orElse(null);
        if (conta == null) return;

        long saldo = conta.getPontosAcumulados() == null ? 0 : conta.getPontosAcumulados();
        long pontosEstornados = Math.min(saldo, credito.getQuantidade());
        if (pontosEstornados <= 0) return;
        conta.setPontosAcumulados(saldo - pontosEstornados);
        contas.save(conta);

        MovimentoPontos estorno = new MovimentoPontos();
        estorno.setContaFidelidadeId(conta.getId());
        estorno.setTipo(TipoMovimentoPontos.ESTORNO);
        estorno.setQuantidade(pontosEstornados);
        estorno.setOrigem("ESTORNO_STRIPE");
        estorno.setPedidoId(pedidoId);
        estorno.setDataHora(new Date());
        movimentos.save(estorno);

        publisher.publishEvent(new AuditoriaEvent("PONTOS_ESTORNADOS", "ContaFidelidade",
                "pedidoId=" + pedidoId + ", quantidade=" + pontosEstornados, null));
    }
}
