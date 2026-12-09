package com.uninter.raiazesdonordeste.fidelidade.domain.service;

import com.uninter.raiazesdonordeste.fidelidade.api.app.dto.share.DescontoFidelidadeDto;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.*;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.CampanhaFidelidadeRepository;
import com.uninter.raiazesdonordeste.lgpd.api.app.ConsentimentoLgpdFacade;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class FidelidadeDomainService {
    private final CampanhaFidelidadeRepository campanhas;
    private final ConsentimentoLgpdFacade consentimentos;
    public FidelidadeDomainService(CampanhaFidelidadeRepository campanhas, ConsentimentoLgpdFacade consentimentos) {
        this.campanhas = campanhas; this.consentimentos = consentimentos;
    }
    public ClasseFidelidade classe(long pontos) { return ClasseFidelidade.porPontos(pontos); }
    public DescontoFidelidadeDto calcular(long pontos, Long clienteId, LocalDate hoje) {
        ClasseFidelidade classe = classe(pontos);
        BigDecimal melhor = classe.getDesconto(); Long campanhaId = null;
        if (consentimentos.possuiConsentimentoMarketing(clienteId)) {
            for (CampanhaFidelidade c : campanhas.findAll()) {
                if (!c.isAtiva() || c.getClasseMinima() == null || !classe.atende(c.getClasseMinima())
                        || hoje.isBefore(c.getDataInicio()) || hoje.isAfter(c.getDataFim())) continue;
                BigDecimal desconto = BigDecimal.valueOf(c.getDesconto());
                if (desconto.compareTo(melhor) > 0) { melhor = desconto; campanhaId = c.getId(); }
            }
        }
        melhor = melhor.min(new BigDecimal("0.50"));
        OrigemDesconto origem = melhor.signum() == 0 ? OrigemDesconto.NENHUM
                : (campanhaId == null ? OrigemDesconto.CLASSE : OrigemDesconto.CAMPANHA);
        return new DescontoFidelidadeDto(melhor, origem, campanhaId, classe);
    }
}
