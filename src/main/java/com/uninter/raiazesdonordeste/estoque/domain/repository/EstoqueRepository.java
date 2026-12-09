package com.uninter.raiazesdonordeste.estoque.domain.repository;

import com.uninter.raiazesdonordeste.estoque.domain.model.Estoque;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EstoqueRepository extends JpaRepository<Estoque, Long> {
    Optional<Estoque> findByUnidadeIdAndProdutoId(Long unidadeId, Long produtoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estoque e where e.unidadeId = :unidadeId and e.produtoId = :produtoId")
    Optional<Estoque> findForUpdate(@Param("unidadeId") Long unidadeId, @Param("produtoId") Long produtoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estoque e where e.id = :id")
    Optional<Estoque> findForUpdateById(@Param("id") Long id);

    List<Estoque> findByUnidadeId(Long unidadeId);
}
