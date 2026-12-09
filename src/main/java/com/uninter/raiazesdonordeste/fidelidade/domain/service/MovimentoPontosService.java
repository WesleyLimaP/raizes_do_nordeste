package com.uninter.raiazesdonordeste.fidelidade.domain.service;

import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.request.MovimentoPontosPostDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.request.MovimentoPontosUpdateDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.response.MovimentoPontosMaxDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.response.MovimentoPontosResumoDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.mapper.MovimentoPontosMapper;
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
        ensureContaExists(request.contaFidelidadeId());
        validar(request.tipo(), request.quantidade());
        MovimentoPontos movimento = movimentoPontosMapper.toEntity(request);
        return movimentoPontosMapper.toModel(movimentoPontosRepository.save(movimento));
    }

    @Transactional
    public MovimentoPontosMaxDto update(Long id, MovimentoPontosUpdateDto request) {
        MovimentoPontos movimento = getMovimentoPontosOrElseThrow(id);
        ensureContaExists(request.contaFidelidadeId());
        validar(request.tipo(), request.quantidade());
        movimento.setContaFidelidadeId(request.contaFidelidadeId());
        movimento.setTipo(TipoMovimentoPontos.valueOf(request.tipo().trim().toUpperCase()));
        movimento.setDataHora(request.dataHora());
        movimento.setQuantidade(request.quantidade());
        movimento.setOrigem(request.origem());
        return movimentoPontosMapper.toModel(movimento);
    }

    @Transactional
    public void delete(Long id) {
        getMovimentoPontosOrElseThrow(id);
        movimentoPontosRepository.deleteById(id);
    }

    private void validar(String tipo, Long quantidade) {
        if (tipo == null || tipo.isBlank()) throw new IllegalArgumentException("Tipo de movimento obrigatorio");
        try {
            TipoMovimentoPontos.valueOf(tipo.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Tipo de movimento invalido: " + tipo, exception);
        }
        if (quantidade == null || quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade de pontos deve ser positiva");
        }
    }

    private void ensureContaExists(Long contaFidelidadeId) {
        if (contaFidelidadeId == null || !contaFidelidadeRepository.existsById(contaFidelidadeId)) {
            throw new ContaFidelidadeNotFoundException(
                    "ContaFidelidade nao encontrada com id: " + contaFidelidadeId);
        }
    }

    private MovimentoPontos getMovimentoPontosOrElseThrow(Long id) {
        return movimentoPontosRepository.findById(id)
                .orElseThrow(() -> new MovimentoPontosNotFoundException(
                        "MovimentoPontos nao encontrado com id: " + id));
    }
}
