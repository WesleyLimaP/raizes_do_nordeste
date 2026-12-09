package com.uninter.raiazesdonordeste.pedido.domain.service;

import com.uninter.raiazesdonordeste.cardapio.domain.model.CardapioItem;
import com.uninter.raiazesdonordeste.cardapio.domain.repository.CardapioRepository;
import com.uninter.raiazesdonordeste.cliente.domain.repository.ClienteRepository;
import com.uninter.raiazesdonordeste.cliente.exceptions.ClienteNotFoundException;
import com.uninter.raiazesdonordeste.core.exceptions.EntityNotRelatedException;
import com.uninter.raiazesdonordeste.pedido.api.model.dto.request.ItemPedidoPostDto;
import com.uninter.raiazesdonordeste.pedido.api.model.dto.request.ItemPedidoUpdateDto;
import com.uninter.raiazesdonordeste.pedido.api.model.dto.request.PedidoPostDto;
import com.uninter.raiazesdonordeste.pedido.api.model.dto.request.PedidoUpdateDto;
import com.uninter.raiazesdonordeste.pedido.api.model.dto.response.ItemPedidoMaxDto;
import com.uninter.raiazesdonordeste.pedido.api.model.dto.response.ItemPedidoResumoDto;
import com.uninter.raiazesdonordeste.pedido.api.model.dto.response.PedidoMaxDto;
import com.uninter.raiazesdonordeste.pedido.api.model.dto.response.PedidoResumoDto;
import com.uninter.raiazesdonordeste.pedido.api.model.mapper.ItemPedidoMapper;
import com.uninter.raiazesdonordeste.pedido.api.model.mapper.PedidoMapper;
import com.uninter.raiazesdonordeste.pedido.domain.model.ItemPedido;
import com.uninter.raiazesdonordeste.pedido.domain.model.Pedido;
import com.uninter.raiazesdonordeste.pedido.domain.model.StatusPedido;
import com.uninter.raiazesdonordeste.pedido.domain.repository.PedidoRepository;
import com.uninter.raiazesdonordeste.pedido.exceptions.PedidoNotFoundException;
import com.uninter.raiazesdonordeste.unidade.domain.repository.UnidadeRepository;
import com.uninter.raiazesdonordeste.unidade.exceptions.UnidadeNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.math.BigDecimal;
import com.uninter.raiazesdonordeste.fidelidade.api.app.ContaFidelidadeFacade;
import com.uninter.raiazesdonordeste.fidelidade.api.app.dto.share.DescontoFidelidadeDto;

@Service
public class PedidoService {
    private final PedidoRepository pedidoRepository;
    private final CardapioRepository cardapioRepository;
    private final ClienteRepository clienteRepository;
    private final UnidadeRepository unidadeRepository;
    private final PedidoMapper pedidoMapper;
    private final ItemPedidoMapper itemPedidoMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final ContaFidelidadeFacade contaFidelidadeFacade;

    public PedidoService(PedidoRepository pedidoRepository, CardapioRepository cardapioRepository, ClienteRepository clienteRepository, UnidadeRepository unidadeRepository, PedidoMapper pedidoMapper, ItemPedidoMapper itemPedidoMapper, ApplicationEventPublisher eventPublisher, ContaFidelidadeFacade contaFidelidadeFacade) {
        this.pedidoRepository = pedidoRepository;
        this.cardapioRepository = cardapioRepository;
        this.clienteRepository = clienteRepository;
        this.unidadeRepository = unidadeRepository;
        this.pedidoMapper = pedidoMapper;
        this.itemPedidoMapper = itemPedidoMapper;
        this.eventPublisher = eventPublisher;
        this.contaFidelidadeFacade = contaFidelidadeFacade;
    }

    @Transactional(readOnly = true)
    public List<PedidoResumoDto> findAll(Long unidadeId, Long clienteId) {
        return pedidoMapper.toCollectionModel(pedidoRepository.findByUnidadeIdAndClienteId(unidadeId, clienteId));
    }

    @Transactional(readOnly = true)
    public PedidoMaxDto findById(Long id) {
        return pedidoMapper.toModel(getPedidoOrElseThrow(id));
    }

    @Transactional
    public PedidoMaxDto save(PedidoPostDto request) {
        getClienteOrElseThrow(request.clienteId());
        getUnidadeOrElseThrow(request.unidadeId());
        Pedido pedido = pedidoMapper.toEntity(request);
        pedido.setStatus(StatusPedido.CRIADO);
        pedido = pedidoRepository.save(pedido);
        eventPublisher.publishEvent(new com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent("PEDIDO_CRIADO", "Pedido", "pedidoId=" + pedido.getId() + ", clienteId=" + pedido.getClienteId() + ", unidadeId=" + pedido.getUnidadeId(), null));
        return pedidoMapper.toModel(pedido);
    }

    @Transactional
    public PedidoMaxDto update(Long id, PedidoUpdateDto request) {
        Pedido pedido = getPedidoOrElseThrow(id);
        ensurePedidoPodeSerEditado(pedido);
        getClienteOrElseThrow(request.clienteId());
        getUnidadeOrElseThrow(request.unidadeId());
        pedido.setCanal(request.canal());
        pedido.setDataHora(request.dataHora());
        pedido.setClienteId(request.clienteId());
        pedido.setUnidadeId(request.unidadeId());
        eventPublisher.publishEvent(new com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent("PEDIDO_ATUALIZADO", "Pedido", "pedidoId=" + pedido.getId(), null));
        return pedidoMapper.toModel(pedido);
    }

    @Transactional
    public PedidoMaxDto aguardarPagamento(Long id) {
        Pedido pedido = getPedidoOrElseThrow(id);
        if (pedidoRepository.findItemsByPedidoId(id).isEmpty()) {
            throw new IllegalStateException("Pedido nao possui itens e nao pode aguardar pagamento");
        }
        if (pedido.getSubtotal() == null || pedido.getValorTotal() == null || pedido.getValorTotal().signum() == 0) congelarValores(pedido);
        pedido.setEventPublisher(eventPublisher);
        pedido.aguardarPagamento();
        return pedidoMapper.toModel(pedido);
    }

    private void congelarValores(Pedido pedido) {
        BigDecimal subtotal = pedido.getValorTotalCalculado().setScale(2, java.math.RoundingMode.HALF_UP);
        DescontoFidelidadeDto desconto = contaFidelidadeFacade.calcularDesconto(pedido.getClienteId());
        BigDecimal valorDesconto = subtotal.multiply(desconto.percentual()).setScale(2, java.math.RoundingMode.HALF_UP);
        pedido.setSubtotal(subtotal); pedido.setPercentualDesconto(desconto.percentual()); pedido.setValorDesconto(valorDesconto);
        pedido.setValorTotal(subtotal.subtract(valorDesconto).setScale(2, java.math.RoundingMode.HALF_UP));
        pedido.setOrigemDesconto(desconto.origem()); pedido.setCampanhaFidelidadeId(desconto.campanhaId());
        eventPublisher.publishEvent(new com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent("DESCONTO_FIDELIDADE_APLICADO", "Pedido", "pedidoId=" + pedido.getId() + ", percentual=" + desconto.percentual() + ", origem=" + desconto.origem(), null));
    }

    @Transactional
    public PedidoMaxDto iniciarPreparo(Long id) {
        Pedido pedido = getPedidoOrElseThrow(id);
        pedido.setEventPublisher(eventPublisher);
        pedido.iniciarPreparo();
        return pedidoMapper.toModel(pedido);
    }

    @Transactional
    public PedidoMaxDto pronto(Long id) {
        Pedido pedido = getPedidoOrElseThrow(id);
        pedido.setEventPublisher(eventPublisher);
        pedido.pronto();
        return pedidoMapper.toModel(pedido);
    }

    @Transactional
    public PedidoMaxDto cancelar(Long id) {
        return cancelar(id, "Nao informado");
    }

    @Transactional
    public PedidoMaxDto cancelar(Long id, String motivo) {
        Pedido pedido = getPedidoOrElseThrow(id);
        pedido.setEventPublisher(eventPublisher);
        pedido.cancelar(motivo);
        return pedidoMapper.toModel(pedido);
    }

    @Transactional
    public PedidoMaxDto entregar(Long id) {
        Pedido pedido = getPedidoOrElseThrow(id);
        pedido.setEventPublisher(eventPublisher);
        pedido.entregar();
        return pedidoMapper.toModel(pedido);
    }

    @Transactional
    public void delete(Long id) {
        Pedido pedido = getPedidoOrElseThrow(id);
        if (pedido.getStatus() != StatusPedido.CRIADO) {
            throw new IllegalStateException("Somente pedidos CRIADO podem ser excluidos; use cancelamento para preservar o historico");
        }
        pedidoRepository.deleteById(id);
        eventPublisher.publishEvent(new com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent("PEDIDO_EXCLUIDO", "Pedido", "pedidoId=" + id, null));
    }

    @Transactional(readOnly = true)
    public List<ItemPedidoResumoDto> findItems(Long pedidoId) {
        getPedidoOrElseThrow(pedidoId);
        return itemPedidoMapper.toCollectionModel(pedidoRepository.findItemsByPedidoId(pedidoId));
    }

    @Transactional(readOnly = true)
    public ItemPedidoMaxDto findItemById(Long pedidoId, Long itemPedidoId) {
        getPedidoOrElseThrow(pedidoId);
        return itemPedidoMapper.toModel(getItemRelatedOrElseThrow(pedidoId, itemPedidoId));
    }

    @Transactional
    public ItemPedidoMaxDto saveItem(Long pedidoId, ItemPedidoPostDto request) {
        Pedido pedido = getPedidoOrElseThrow(pedidoId);
        ensureItemsCanBeChanged(pedido);
        CardapioItem cardapioItem = getItemDisponivelOrElseThrow(pedido, request.produtoId());
        ItemPedido itemPedido = itemPedidoMapper.toEntity(request, pedidoId);
        itemPedido.setPrecoUnitario(cardapioItem.getPrecoLocal());
        itemPedido = pedidoRepository.saveItem(itemPedido);
        return itemPedidoMapper.toModel(itemPedido);
    }

    @Transactional
    public ItemPedidoMaxDto updateItem(Long pedidoId, Long itemPedidoId, ItemPedidoUpdateDto request) {
        Pedido pedido = getPedidoOrElseThrow(pedidoId);
        ensureItemsCanBeChanged(pedido);
        ItemPedido itemPedido = getItemRelatedOrElseThrow(pedidoId, itemPedidoId);
        CardapioItem cardapioItem = getItemDisponivelOrElseThrow(pedido, itemPedido.getProduto().getId());
        itemPedido.setPrecoUnitario(cardapioItem.getPrecoLocal());
        itemPedido.setQuantidade(request.quantidade());
        return itemPedidoMapper.toModel(itemPedido);
    }

    @Transactional
    public void deleteItem(Long pedidoId, Long itemPedidoId) {
        Pedido pedido = getPedidoOrElseThrow(pedidoId);
        ensureItemsCanBeChanged(pedido);
        ItemPedido item = getItemRelatedOrElseThrow(pedidoId, itemPedidoId);
        pedido.getItems().removeIf(i -> i.getId().equals(itemPedidoId));
        pedidoRepository.deleteItem(item);
    }

    private Pedido getPedidoOrElseThrow(Long pedidoId) {
        return pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new PedidoNotFoundException("Pedido nao encontrado com id: " + pedidoId));
    }

    private ItemPedido getItemRelatedOrElseThrow(Long pedidoId, Long itemPedidoId) {
        return pedidoRepository.findItemById(itemPedidoId, pedidoId)
                .orElseThrow(() -> new EntityNotRelatedException("nenhum item do pedido com id: " + itemPedidoId + " encontrado em pedido de id: " + pedidoId, pedidoId, itemPedidoId));
    }

    private CardapioItem getItemDisponivelOrElseThrow(Pedido pedido, Long produtoId) {
        return cardapioRepository.findItemDisponivelByUnidadeAndProduto(
                        pedido.getUnidadeId(), produtoId, java.time.LocalDate.now())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Produto nao esta disponivel no cardapio da unidade do pedido: " + produtoId));
    }

    private void ensurePedidoPodeSerEditado(Pedido pedido) {
        if (pedido.getStatus() != StatusPedido.CRIADO) {
            throw new IllegalStateException("Pedido so pode ser alterado enquanto estiver CRIADO");
        }
    }

    private void ensureItemsCanBeChanged(Pedido pedido) {
        if (pedido.getStatus() != StatusPedido.CRIADO) {
            throw new IllegalStateException("Itens do pedido so podem ser alterados enquanto o pedido estiver CRIADO");
        }
    }

    private void getUnidadeOrElseThrow(Long unidadeId) {
        if (!unidadeRepository.existsById(unidadeId)) {
            throw new UnidadeNotFoundException("Unidade nao encontrada com id: " + unidadeId);
        }
    }

    private void getClienteOrElseThrow(Long clienteId) {
        if (!clienteRepository.existsById(clienteId)) {
            throw new ClienteNotFoundException("Cliente nao encontrado com id: " + clienteId);
        }
    }

}
