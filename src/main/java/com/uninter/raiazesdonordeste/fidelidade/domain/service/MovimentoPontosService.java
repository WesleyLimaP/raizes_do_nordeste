package com.uninter.raiazesdonordeste.fidelidade.domain.service;

import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.request.MovimentoPontosPostDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.request.MovimentoPontosUpdateDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.response.MovimentoPontosMaxDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.response.MovimentoPontosResumoDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.mapper.MovimentoPontosMapper;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.ContaFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.MovimentoPontos;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.TipoMovimentoPontos;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.ContaFidelidadeRepository;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.MovimentoPontosRepository;
import com.uninter.raiazesdonordeste.fidelidade.exceptions.ContaFidelidadeNotFoundException;
import com.uninter.raiazesdonordeste.fidelidade.exceptions.MovimentoPontosNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MovimentoPontosService {
    private static final long SALDO_MAXIMO = 100L;

    private final MovimentoPontosRepository movimentoPontosRepository;
    private final MovimentoPontosMapper movimentoPontosMapper;
    private final ContaFidelidadeRepository contaFidelidadeRepository;

    public MovimentoPontosService(MovimentoPontosRepository movimentoPontosRepository,
                                  MovimentoPontosMapper movimentoPontosMapper,
                                  ContaFidelidadeRepository contaFidelidadeRepository) {
        this.movimentoPontosRepository = movimentoPontosRepository;
        this.movimentoPontosMapper = movimentoPontosMapper;
        this.contaFidelidadeRepository = contaFidelidadeRepository;
    }

    @Transactional(readOnly = true)
    public List<MovimentoPontosResumoDto> findAll() {
        return movimentoPontosMapper.toCollectionModel(movimentoPontosRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<MovimentoPontosResumoDto> findByContaFidelidadeId(Long contaFidelidadeId) {
        ensureContaExists(contaFidelidadeId);
        return movimentoPontosMapper.toCollectionModel(
                movimentoPontosRepository.findByContaFidelidadeIdOrderByDataHoraDescIdDesc(contaFidelidadeId));
    }

    @Transactional(readOnly = true)
    public MovimentoPontosMaxDto findById(Long id) {
        return movimentoPontosMapper.toModel(getMovimentoPontosOrElseThrow(id));
    }

    @Transactional
    public MovimentoPontosMaxDto save(MovimentoPontosPostDto request) {
        ContaFidelidade conta = getContaOrElseThrow(request.contaFidelidadeId());
        TipoMovimentoPontos tipo = validar(request.tipo(), request.quantidade());
        ajustarSaldo(conta, tipo, request.quantidade());

        MovimentoPontos movimento = movimentoPontosMapper.toEntity(request);
        movimento.setTipo(tipo);
        MovimentoPontos salvo = movimentoPontosRepository.save(movimento);
        contaFidelidadeRepository.save(conta);
        return movimentoPontosMapper.toModel(salvo);
    }

    @Transactional
    public MovimentoPontosMaxDto update(Long id, MovimentoPontosUpdateDto request) {
        MovimentoPontos movimento = getMovimentoPontosOrElseThrow(id);
        ContaFidelidade contaAnterior = getContaOrElseThrow(movimento.getContaFidelidadeId());
        ContaFidelidade contaNova = getContaOrElseThrow(request.contaFidelidadeId());
        TipoMovimentoPontos novoTipo = validar(request.tipo(), request.quantidade());

        ajustarSaldo(contaAnterior, movimento.getTipo(), -movimento.getQuantidade());
        if (!contaAnterior.getId().equals(contaNova.getId())) {
            contaFidelidadeRepository.save(contaAnterior);
        }
        ajustarSaldo(contaNova, novoTipo, request.quantidade());

        movimento.setContaFidelidadeId(request.contaFidelidadeId());
        movimento.setTipo(novoTipo);
        movimento.setDataHora(request.dataHora());
        movimento.setQuantidade(request.quantidade());
        movimento.setOrigem(request.origem());
        contaFidelidadeRepository.save(contaNova);
        return movimentoPontosMapper.toModel(movimento);
    }

    @Transactional
    public void delete(Long id) {
        MovimentoPontos movimento = getMovimentoPontosOrElseThrow(id);
        ContaFidelidade conta = getContaOrElseThrow(movimento.getContaFidelidadeId());
        ajustarSaldo(conta, movimento.getTipo(), -movimento.getQuantidade());
        movimentoPontosRepository.deleteById(id);
        contaFidelidadeRepository.save(conta);
    }

    private TipoMovimentoPontos validar(String tipo, Long quantidade) {
        if (tipo == null || tipo.isBlank()) {
            throw new IllegalArgumentException("Tipo de movimento obrigatorio");
        }
        if (quantidade == null || quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade de pontos deve ser positiva");
        }
        try {
            return TipoMovimentoPontos.valueOf(tipo.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Tipo de movimento invalido: " + tipo, exception);
        }
    }

    private void ajustarSaldo(ContaFidelidade conta, TipoMovimentoPontos tipo, long quantidade) {
        long saldoAtual = conta.getPontosAcumulados() == null ? 0L : conta.getPontosAcumulados();
        long saldoNovo = tipo == TipoMovimentoPontos.CREDITO
                ? saldoAtual + quantidade
                : saldoAtual - quantidade;
        if (saldoNovo < 0 || saldoNovo > SALDO_MAXIMO) {
            throw new IllegalArgumentException("Movimento deixaria o saldo fora do intervalo de 0 a 100 pontos");
        }
        conta.setPontosAcumulados(saldoNovo);
    }

    private ContaFidelidade getContaOrElseThrow(Long id) {
        if (id == null) throw new ContaFidelidadeNotFoundException("ContaFidelidade obrigatoria");
        return contaFidelidadeRepository.findById(id)
                .orElseThrow(() -> new ContaFidelidadeNotFoundException(
                        "ContaFidelidade nao encontrada com id: " + id));
    }

    private MovimentoPontos getMovimentoPontosOrElseThrow(Long id) {
        return movimentoPontosRepository.findById(id)
                .orElseThrow(() -> new MovimentoPontosNotFoundException(
                        "MovimentoPontos nao encontrado com id: " + id));
    }
}
