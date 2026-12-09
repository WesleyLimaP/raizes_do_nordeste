package com.uninter.raiazesdonordeste.fidelidade.domain.service;

import com.uninter.raiazesdonordeste.fidelidade.domain.model.*;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.*;
import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.Date;

@Component
public class ExpiracaoFidelidadeJob {
    private final ContaFidelidadeRepository contas; private final MovimentoPontosRepository movimentos; private final ApplicationEventPublisher publisher; private final Clock clock; private final int meses;
    public ExpiracaoFidelidadeJob(ContaFidelidadeRepository contas, MovimentoPontosRepository movimentos, ApplicationEventPublisher publisher, @Value("${app.fidelidade.inatividade-meses:4}") int meses) { this(contas,movimentos,publisher,Clock.systemDefaultZone(),meses); }
    ExpiracaoFidelidadeJob(ContaFidelidadeRepository c, MovimentoPontosRepository m, ApplicationEventPublisher p, Clock clock, int meses) { contas=c; movimentos=m; publisher=p; this.clock=clock; this.meses=meses; }
    @Scheduled(cron="${app.fidelidade.job-cron:0 0 2 * * *}") @Transactional
    public void expirar() { LocalDate limite=LocalDate.now(clock).minusMonths(meses); contas.findAll().forEach(c -> { if(c.getPontosAcumulados()<50 && c.getPontosAcumulados()>0 && c.getUltimaCompraEm()!=null && c.getUltimaCompraEm().isBefore(limite)) { long n=c.getPontosAcumulados(); MovimentoPontos m=new MovimentoPontos(); m.setContaFidelidadeId(c.getId()); m.setTipo(TipoMovimentoPontos.EXPIRACAO); m.setQuantidade(n); m.setOrigem("INATIVIDADE"); m.setDataHora(new Date()); movimentos.save(m); c.setPontosAcumulados(0L); contas.save(c); publisher.publishEvent(new AuditoriaEvent("PONTOS_EXPIRADOS","ContaFidelidade","contaId="+c.getId()+", quantidade="+n,null)); }}); }
}
