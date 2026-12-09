package com.uninter.raiazesdonordeste.estoque.domain.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "tb_movimentacao_estoque")
public class MovimentacaoEstoque {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private TipoMovimentacaoEstoque tipo;

    private Long estoqueId;
    private Long unidadeId;
    private Long produtoId;
    private Long pedidoId;
    private Integer quantidade;
    private Integer quantidadeAnterior;
    private Integer quantidadePosterior;
    private String origem;
    private LocalDateTime dataHora;
}
