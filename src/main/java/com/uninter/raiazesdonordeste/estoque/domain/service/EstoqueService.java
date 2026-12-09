package com.uninter.raiazesdonordeste.estoque.domain.service;

import com.uninter.raiazesdonordeste.estoque.api.model.dto.EstoqueMovimentacaoDto;
import com.uninter.raiazesdonordeste.estoque.api.model.dto.response.EstoqueMaxDto;
import com.uninter.raiazesdonordeste.estoque.api.model.dto.response.EstoqueResumoDto;
import com.uninter.raiazesdonordeste.estoque.api.model.dto.response.EstoqueMovimentacaoResumoDto;
import com.uninter.raiazesdonordeste.estoque.api.model.mapper.EstoqueMapper;
import com.uninter.raiazesdonordeste.estoque.domain.model.*;
import com.uninter.raiazesdonordeste.estoque.domain.repository.EstoqueRepository;
import com.uninter.raiazesdonordeste.estoque.domain.repository.MovimentacaoEstoqueRepository;
import com.uninter.raiazesdonordeste.estoque.exceptions.EstoqueNotFoundException;
import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class EstoqueService {
    @Autowired
    private EstoqueRepository estoqueRepository;
    @Autowired
    private MovimentacaoEstoqueRepository movimentacaoRepository;
    @Autowired
    private EstoqueMapper estoqueMapper;
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<EstoqueResumoDto> findAll() {
        return estoqueMapper.toCollectionModel(estoqueRepository.findAll());
    }

    @Transactional(readOnly = true)
    public EstoqueMaxDto findById(Long id) {
        return estoqueMapper.toModel(findByIdOrElseThrow(id));
    }

    @Transactional(readOnly = true)
    public EstoqueMaxDto findById(Long unidadeId, Long produtoId) {
        return estoqueMapper.toModel(findByUnidadeIdAndProdutoIdOrElseThrow(unidadeId, produtoId));
    }

    @Transactional(readOnly = true)
    public List<EstoqueMovimentacaoResumoDto> findMovimentacoes() {
        return movimentacaoRepository.findAllByOrderByDataHoraDescIdDesc().stream()
                .map(this::toMovimentacaoDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EstoqueMovimentacaoResumoDto> findMovimentacoesPorPedido(Long pedidoId) {
        return movimentacaoRepository.findByPedidoIdOrderByDataHoraDescIdDesc(pedidoId).stream()
                .map(this::toMovimentacaoDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EstoqueResumoDto> findAllByUnidade(Long unidadeId) {
        return estoqueMapper.toCollectionModel(estoqueRepository.findByUnidadeId(unidadeId));
    }

    @Transactional
    public EstoqueMaxDto updateQuantidadeAtualEntrada(Long unidadeId, Long produtoId, EstoqueMovimentacaoDto request) {
        Estoque estoque = findForUpdateOrElseThrow(unidadeId, produtoId);
        int quantidade = validarQuantidade(request);
        int anterior = estoque.getQuantidadeAtual();
        int atual = adicionar(anterior, quantidade);
        estoque.setQuantidadeAtual(atual);
        registrar(estoque, TipoMovimentacaoEstoque.ENTRADA, quantidade, null, "ENTRADA_MANUAL", anterior, atual);
        return estoqueMapper.toModel(estoque);
    }

    @Transactional
    public EstoqueMaxDto updateQuantidadeAtualEntrada(Long id, EstoqueMovimentacaoDto request) {
        Estoque estoque = findForUpdateOrElseThrow(id);
        int quantidade = validarQuantidade(request);
        int anterior = estoque.getQuantidadeAtual();
        int atual = adicionar(anterior, quantidade);
        estoque.setQuantidadeAtual(atual);
        registrar(estoque, TipoMovimentacaoEstoque.ENTRADA, quantidade, null, "ENTRADA_MANUAL", anterior, atual);
        return estoqueMapper.toModel(estoque);
    }

    @Transactional
    public EstoqueMaxDto updateQuantidadeAtualSaida(Long unidadeId, Long produtoId, EstoqueMovimentacaoDto request) {
        Estoque estoque = findForUpdateOrElseThrow(unidadeId, produtoId);
        int quantidade = validarQuantidade(request);
        int anterior = estoque.getQuantidadeAtual();
        int atual = remover(anterior, quantidade);
        estoque.setQuantidadeAtual(atual);
        registrar(estoque, TipoMovimentacaoEstoque.SAIDA, quantidade, null, "SAIDA_MANUAL", anterior, atual);
        return estoqueMapper.toModel(estoque);
    }

    @Transactional
    public EstoqueMaxDto updateQuantidadeAtualSaida(Long id, EstoqueMovimentacaoDto request) {
        Estoque estoque = findForUpdateOrElseThrow(id);
        int quantidade = validarQuantidade(request);
        int anterior = estoque.getQuantidadeAtual();
        int atual = remover(anterior, quantidade);
        estoque.setQuantidadeAtual(atual);
        registrar(estoque, TipoMovimentacaoEstoque.SAIDA, quantidade, null, "SAIDA_MANUAL", anterior, atual);
        return estoqueMapper.toModel(estoque);
    }

    @Transactional
    public void baixarQuantidade(Long unidadeId, Long produtoId, Long quantidade) {
        baixarQuantidade(unidadeId, produtoId, quantidade, null, "PEDIDO_CONFIRMADO");
    }

    @Transactional
    public void baixarQuantidade(Long unidadeId, Long produtoId, Long quantidade, Long pedidoId, String origem) {
        if (quantidade == null || quantidade <= 0 || quantidade > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Quantidade de baixa invalida: " + quantidade);
        }
        Estoque estoque = findForUpdateOrElseThrow(unidadeId, produtoId);
        int anterior = estoque.getQuantidadeAtual();
        int atual = remover(anterior, quantidade.intValue());
        estoque.setQuantidadeAtual(atual);
        registrar(estoque, TipoMovimentacaoEstoque.SAIDA, quantidade.intValue(), pedidoId, origem, anterior, atual);
    }

    @Transactional
    public void estornarBaixasDoPedido(Long pedidoId) {
        if (pedidoId == null) throw new IllegalArgumentException("pedidoId obrigatorio");
        List<MovimentacaoEstoque> saidas = movimentacaoRepository.findByPedidoIdAndTipo(
                pedidoId, TipoMovimentacaoEstoque.SAIDA);
        if (!movimentacaoRepository.findByPedidoIdAndTipo(pedidoId, TipoMovimentacaoEstoque.ESTORNO).isEmpty()) return;
        Map<String, Integer> quantidadesPorProduto = saidas.stream().collect(Collectors.groupingBy(
                s -> s.getUnidadeId() + ":" + s.getProdutoId(), Collectors.summingInt(MovimentacaoEstoque::getQuantidade)));
        for (Map.Entry<String, Integer> entrada : quantidadesPorProduto.entrySet()) {
            String[] partes = entrada.getKey().split(":");
            Long unidadeId = Long.valueOf(partes[0]);
            Long produtoId = Long.valueOf(partes[1]);
            Estoque estoque = findForUpdateOrElseThrow(unidadeId, produtoId);
            int anterior = estoque.getQuantidadeAtual();
            int atual = adicionar(anterior, entrada.getValue());
            estoque.setQuantidadeAtual(atual);
            registrar(estoque, TipoMovimentacaoEstoque.ESTORNO, entrada.getValue(), pedidoId,
                    "ESTORNO_STRIPE", anterior, atual);
        }
        if (!saidas.isEmpty()) {
            eventPublisher.publishEvent(new AuditoriaEvent("ESTOQUE_ESTORNADO", "Estoque",
                    "pedidoId=" + pedidoId + ", saidasRevertidas=" + saidas.size(), null));
        }
    }

    @Transactional
    public void criarEstoque(Long unidadeId, Long produtoId) {
        if (estoqueRepository.findByUnidadeIdAndProdutoId(unidadeId, produtoId).isEmpty()) {
            estoqueRepository.save(new Estoque(0, 0, unidadeId, produtoId));
        }
    }

    private Estoque findByIdOrElseThrow(Long id) {
        return estoqueRepository.findById(id)
                .orElseThrow(() -> new EstoqueNotFoundException("estoque com id: " + id + " nao encontrado"));
    }

    private Estoque findForUpdateOrElseThrow(Long id) {
        Estoque estoque = findByIdOrElseThrow(id);
        return estoqueRepository.findForUpdateById(estoque.getId()).orElseThrow();
    }

    private Estoque findForUpdateOrElseThrow(Long unidadeId, Long produtoId) {
        return estoqueRepository.findForUpdate(unidadeId, produtoId)
                .orElseThrow(() -> new EstoqueNotFoundException(
                        "estoque nao encontrado para unidade " + unidadeId + " e produto " + produtoId));
    }

    private int validarQuantidade(EstoqueMovimentacaoDto request) {
        if (request == null || request.quantidade() == null || request.quantidade() <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser maior que zero");
        }
        return request.quantidade();
    }

    private int adicionar(int atual, int quantidade) {
        if (quantidade > Integer.MAX_VALUE - atual) {
            throw new IllegalArgumentException("Quantidade de estoque excede o limite suportado");
        }
        return atual + quantidade;
    }

    private int remover(int atual, int quantidade) {
        if (quantidade > atual) {
            throw new IllegalStateException("Estoque insuficiente: disponivel=" + atual + ", solicitado=" + quantidade);
        }
        return atual - quantidade;
    }

    private EstoqueMovimentacaoResumoDto toMovimentacaoDto(MovimentacaoEstoque movimento) {
        return new EstoqueMovimentacaoResumoDto(movimento.getId(), movimento.getTipo(),
                movimento.getEstoqueId(), movimento.getUnidadeId(), movimento.getProdutoId(),
                movimento.getPedidoId(), movimento.getQuantidade(), movimento.getQuantidadeAnterior(),
                movimento.getQuantidadePosterior(), movimento.getOrigem(), movimento.getDataHora());
    }

    private void registrar(Estoque estoque, TipoMovimentacaoEstoque tipo, int quantidade, Long pedidoId,
                           String origem, int anterior, int posterior) {
        MovimentacaoEstoque movimento = new MovimentacaoEstoque();
        movimento.setTipo(tipo);
        movimento.setEstoqueId(estoque.getId());
        movimento.setUnidadeId(estoque.getUnidadeId());
        movimento.setProdutoId(estoque.getProdutoId());
        movimento.setPedidoId(pedidoId);
        movimento.setQuantidade(quantidade);
        movimento.setQuantidadeAnterior(anterior);
        movimento.setQuantidadePosterior(posterior);
        movimento.setOrigem(origem);
        movimento.setDataHora(LocalDateTime.now());
        movimentacaoRepository.save(movimento);
        eventPublisher.publishEvent(new AuditoriaEvent("ESTOQUE_" + tipo.name(), "Estoque",
                "estoqueId=" + estoque.getId() + ", unidadeId=" + estoque.getUnidadeId()
                        + ", produtoId=" + estoque.getProdutoId() + ", quantidade=" + quantidade
                        + ", quantidadeAnterior=" + anterior + ", quantidadeAtual=" + posterior
                        + (pedidoId == null ? "" : ", pedidoId=" + pedidoId), null));
    }
}
