package com.uninter.raiazesdonordeste.fidelidade.domain.service;

import com.uninter.raiazesdonordeste.fidelidade.api.app.dto.share.DescontoFidelidadeDto;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.CampanhaFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.ClasseFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.OrigemDesconto;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.CampanhaFidelidadeRepository;
import com.uninter.raiazesdonordeste.lgpd.api.app.ConsentimentoLgpdFacade;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class FidelidadeDomainService {
    private static final BigDecimal DESCONTO_MAXIMO = new BigDecimal("0.50");
    private final CampanhaFidelidadeRepository campanhas;
    private final ConsentimentoLgpdFacade consentimentos;

    public FidelidadeDomainService(CampanhaFidelidadeRepository campanhas, ConsentimentoLgpdFacade consentimentos) {
        this.campanhas = campanhas;
        this.consentimentos = consentimentos;
    }

    public ClasseFidelidade classe(long pontos) {
        if (pontos < 0) throw new IllegalArgumentException("Pontos nao podem ser negativos");
        return ClasseFidelidade.porPontos(Math.min(pontos, 100));
    }

    public DescontoFidelidadeDto calcular(long pontos, Long clienteId, LocalDate hoje) {
        ClasseFidelidade classe = classe(pontos);
        BigDecimal melhor = classe.getDesconto();
        Long campanhaId = null;

        if (clienteId != null && consentimentos.possuiConsentimentoMarketing(clienteId)) {
            for (CampanhaFidelidade campanha : campanhas.findAll()) {
                if (!elegivel(campanha, classe, hoje)) continue;
                BigDecimal desconto = BigDecimal.valueOf(campanha.getDesconto());
                if (desconto.compareTo(melhor) > 0) {
                    melhor = desconto;
                    campanhaId = campanha.getId();
                }
            }
        }

        melhor = melhor.min(DESCONTO_MAXIMO);
        OrigemDesconto origem = melhor.signum() == 0 ? OrigemDesconto.NENHUM
                : (campanhaId == null ? OrigemDesconto.CLASSE : OrigemDesconto.CAMPANHA);
        return new DescontoFidelidadeDto(melhor, origem, campanhaId, classe);
    }

    private boolean elegivel(CampanhaFidelidade campanha, ClasseFidelidade classe, LocalDate hoje) {
        return campanha != null && campanha.isAtiva() && campanha.getDesconto() != null
                && campanha.getClasseMinima() != null && classe.atende(campanha.getClasseMinima())
                && campanha.getDataInicio() != null && campanha.getDataFim() != null
                && !hoje.isBefore(campanha.getDataInicio()) && !hoje.isAfter(campanha.getDataFim());
    }
}
