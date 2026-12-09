package com.uninter.raiazesdonordeste.fidelidade.api.model.dto.request;

import com.uninter.raiazesdonordeste.fidelidade.domain.model.ClasseFidelidade;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CampanhaFidelidadeUpdateDto(
        @NotBlank String nome,
        @NotBlank String criterioSegmentacao,
        @NotNull @DecimalMin("0.0") @DecimalMax("0.50") Double desconto,
        ClasseFidelidade classeMinima,
        LocalDate dataInicio,
        LocalDate dataFim,
        Boolean ativa
) {
}
