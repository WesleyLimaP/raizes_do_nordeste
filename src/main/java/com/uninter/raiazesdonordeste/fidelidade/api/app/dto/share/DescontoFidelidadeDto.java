package com.uninter.raiazesdonordeste.fidelidade.api.app.dto.share;

import com.uninter.raiazesdonordeste.fidelidade.domain.model.ClasseFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.OrigemDesconto;
import java.math.BigDecimal;

public record DescontoFidelidadeDto(BigDecimal percentual, OrigemDesconto origem, Long campanhaId, ClasseFidelidade classe) {}
