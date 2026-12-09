package com.uninter.raiazesdonordeste.estoque.domain.service;

import com.uninter.raiazesdonordeste.estoque.api.model.dto.EstoqueMovimentacaoDto;
import com.uninter.raiazesdonordeste.estoque.api.model.dto.response.EstoqueMaxDto;
import com.uninter.raiazesdonordeste.estoque.api.model.dto.response.EstoqueResumoDto;
import com.uninter.raiazesdonordeste.estoque.api.model.mapper.EstoqueMapper;
import com.uninter.raiazesdonordeste.estoque.domain.model.Estoque;
import com.uninter.raiazesdonordeste.estoque.domain.repository.EstoqueRepository;
import com.uninter.raiazesdonordeste.estoque.exceptions.EstoqueNotFoundException;
import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EstoqueService {
    @Autowired
    private EstoqueRepository estoqueRepository;
    @Autowired
    private EstoqueMapper estoqueMapper;
    @Autowired
    private ApplicationEventPublisher eventPublisher;


    @Transactional(readOnly = true)
    public List<EstoqueResumoDto> findAll() {
        var estoque = estoqueRepository.findAll();
        return estoqueMapper.toCollectionModel(estoque);
    }

    @Transactional(readOnly = true)
    public EstoqueMaxDto findById(Long id) {
        var estoque = findByIdOrElseThrow(id);
        return estoqueMapper.toModel(estoque);
    }

    @Transactional(readOnly = true)
    public EstoqueMaxDto findById(Long unidadeId, Long produtoId) {
        var estoque = findByUnidadeIdAndProdutoIdOrElseThrow(unidadeId, produtoId);
        return estoqueMapper.toModel(estoque);
    }

    @Transactional(readOnly = true)
    private @NonNull Estoque findByIdOrElseThrow(Long id) {
        return estoqueRepository.findById(id)
                .orElseThrow(() -> new EstoqueNotFoundException("estoque com id: " + id + " nao encontrado"));
    }

    @Transactional(readOnly = true)
    private @NonNull Estoque findByUnidadeIdAndProdutoIdOrElseThrow(Long unidadeId, Long produtoId) {
        return estoqueRepository.findByUnidadeIdAndProdutoId(unidadeId, produtoId)
                .orElseThrow(() -> new EstoqueNotFoundException("estoque nao encontrado para unidade "
                        + unidadeId + " e produto " + produtoId));
    }

    @Transactional
    public EstoqueMaxDto updateQuantidadeAtualEntrada(Long unidadeId, Long produtoId, EstoqueMovimentacaoDto request) {
        var estoque = findByUnidadeIdAndProdutoIdOrElseThrow(unidadeId, produtoId);
        int anterior = estoque.getQuantidadeAtual();
        var response = adicionarQuantidade(estoque, request.quantidade());
        publicarAuditoria("ESTOQUE_ENTRADA_MANUAL", unidadeId, produtoId, request.quantidade(), anterior, estoque.getQuantidadeAtual());
        return response;
    }

    @Transactional
    public EstoqueMaxDto updateQuantidadeAtualEntrada(Long id, EstoqueMovimentacaoDto request) {
        var estoque = findByIdOrElseThrow(id);
        int anterior = estoque.getQuantidadeAtual();
        var response = adicionarQuantidade(estoque, request.quantidade());
        publicarAuditoria("ESTOQUE_ENTRADA_MANUAL", estoque.getUnidadeId(), estoque.getProdutoId(), request.quantidade(), anterior, estoque.getQuantidadeAtual());
        return response;
    }

    @Transactional
    public EstoqueMaxDto updateQuantidadeAtualSaida(Long unidadeId, Long produtoId, EstoqueMovimentacaoDto request) {
        var estoque = findByUnidadeIdAndProdutoIdOrElseThrow(unidadeId, produtoId);
        int anterior = estoque.getQuantidadeAtual();
        var response = removerQuantidade(estoque, request.quantidade());
        publicarAuditoria("ESTOQUE_SAIDA_MANUAL", unidadeId, produtoId, request.quantidade(), anterior, estoque.getQuantidadeAtual());
        return response;
    }

    @Transactional
    public EstoqueMaxDto updateQuantidadeAtualSaida(Long id, EstoqueMovimentacaoDto request) {
        var estoque = findByIdOrElseThrow(id);
        int anterior = estoque.getQuantidadeAtual();
        var response = removerQuantidade(estoque, request.quantidade());
        publicarAuditoria("ESTOQUE_SAIDA_MANUAL", estoque.getUnidadeId(), estoque.getProdutoId(), request.quantidade(), anterior, estoque.getQuantidadeAtual());
        return response;
    }

    /** Baixa uma quantidade originada por um evento de dominio. */
    @Transactional
    public void baixarQuantidade(Long unidadeId, Long produtoId, Long quantidade) {
        if (quantidade == null || quantidade <= 0 || quantidade > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Quantidade de baixa invalida: " + quantidade);
        }
        var estoque = findByUnidadeIdAndProdutoIdOrElseThrow(unidadeId, produtoId);
        removerQuantidade(estoque, quantidade.intValue());
    }

    private EstoqueMaxDto adicionarQuantidade(Estoque estoque, Integer quantidade) {
        estoque.setQuantidadeAtual(estoque.getQuantidadeAtual() + quantidade);
        return estoqueMapper.toModel(estoque);
    }

    private EstoqueMaxDto removerQuantidade(Estoque estoque, Integer quantidade) {
        estoque.setQuantidadeAtual(estoque.getQuantidadeAtual() - quantidade);
        return estoqueMapper.toModel(estoque);
    }

    @Transactional(readOnly = true)
    public List<EstoqueResumoDto> findAllByUnidade(Long unidadeId) {
        var estoque = estoqueRepository.findByUnidadeId(unidadeId);
        return estoqueMapper.toCollectionModel(estoque);
    }

    @Transactional
    public void criarEstoque(Long unidadeId, Long produtoId) {
        var entity = estoqueRepository.findByUnidadeIdAndProdutoId(unidadeId, produtoId);
        if (entity.isEmpty()) {
            estoqueRepository.save(new Estoque(0, 0,unidadeId, produtoId));
        }
    }

    private void publicarAuditoria(String acao, Long unidadeId, Long produtoId,
                                   Integer quantidade, Integer anterior, Integer atual) {
        eventPublisher.publishEvent(new AuditoriaEvent(acao, "Estoque",
                "unidadeId=" + unidadeId + ", produtoId=" + produtoId
                        + ", quantidade=" + quantidade + ", quantidadeAnterior=" + anterior
                        + ", quantidadeAtual=" + atual, null));
    }
}
