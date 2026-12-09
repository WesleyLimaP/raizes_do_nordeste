package com.uninter.raiazesdonordeste.estoque.domain.repository;

import com.uninter.raiazesdonordeste.estoque.domain.model.MovimentacaoEstoque;
import com.uninter.raiazesdonordeste.estoque.domain.model.TipoMovimentacaoEstoque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {
    List<MovimentacaoEstoque> findByPedidoIdAndTipo(Long pedidoId, TipoMovimentacaoEstoque tipo);

    List<MovimentacaoEstoque> findAllByOrderByDataHoraDescIdDesc();

    List<MovimentacaoEstoque> findByPedidoIdOrderByDataHoraDescIdDesc(Long pedidoId);
}
