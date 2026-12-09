package com.uninter.raiazesdonordeste.fidelidade.domain.repository;

import com.uninter.raiazesdonordeste.fidelidade.domain.model.MovimentoPontos;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.TipoMovimentoPontos;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MovimentoPontosRepository extends JpaRepository<MovimentoPontos, Long> {
    boolean existsByPedidoIdAndTipo(Long pedidoId, TipoMovimentoPontos tipo);

    Optional<MovimentoPontos> findFirstByPedidoIdAndTipo(Long pedidoId, TipoMovimentoPontos tipo);

    List<MovimentoPontos> findByContaFidelidadeIdOrderByDataHoraDescIdDesc(Long contaFidelidadeId);
}
