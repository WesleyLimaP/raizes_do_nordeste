package com.uninter.raiazesdonordeste.fidelidade.domain.service;

import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.request.CampanhaFidelidadePostDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.request.CampanhaFidelidadeUpdateDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.response.CampanhaFidelidadeMaxDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.dto.response.CampanhaFidelidadeResumoDto;
import com.uninter.raiazesdonordeste.fidelidade.api.model.mapper.CampanhaFidelidadeMapper;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.CampanhaFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.model.ClasseFidelidade;
import com.uninter.raiazesdonordeste.fidelidade.domain.repository.CampanhaFidelidadeRepository;
import com.uninter.raiazesdonordeste.fidelidade.exceptions.CampanhaFidelidadeNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class CampanhaFidelidadeService {
    private final CampanhaFidelidadeRepository campanhaFidelidadeRepository;
    private final CampanhaFidelidadeMapper campanhaFidelidadeMapper;

    public CampanhaFidelidadeService(CampanhaFidelidadeRepository campanhaFidelidadeRepository,
                                     CampanhaFidelidadeMapper campanhaFidelidadeMapper) {
        this.campanhaFidelidadeRepository = campanhaFidelidadeRepository;
        this.campanhaFidelidadeMapper = campanhaFidelidadeMapper;
    }

    @Transactional(readOnly = true)
    public List<CampanhaFidelidadeResumoDto> findAll() {
        return campanhaFidelidadeMapper.toCollectionModel(campanhaFidelidadeRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<CampanhaFidelidadeResumoDto> findByClienteId(Long clienteId) {
        return campanhaFidelidadeMapper.toCollectionModel(campanhaFidelidadeRepository.findByClienteId(clienteId));
    }

    @Transactional(readOnly = true)
    public CampanhaFidelidadeMaxDto findById(Long id) {
        return campanhaFidelidadeMapper.toModel(getCampanhaFidelidadeOrElseThrow(id));
    }

    @Transactional
    public CampanhaFidelidadeMaxDto save(CampanhaFidelidadePostDto request) {
        CampanhaFidelidade campanha = campanhaFidelidadeMapper.toEntity(request);
        aplicarPadroes(campanha, request.classeMinima(), request.dataInicio(), request.dataFim(), request.ativa(),
                request.idadeMinima(), request.idadeMaxima(), request.perfilCliente());
        validar(campanha);
        return campanhaFidelidadeMapper.toModel(campanhaFidelidadeRepository.save(campanha));
    }

    @Transactional
    public CampanhaFidelidadeMaxDto update(Long id, CampanhaFidelidadeUpdateDto request) {
        CampanhaFidelidade campanha = getCampanhaFidelidadeOrElseThrow(id);
        campanha.setNome(request.nome());
        campanha.setCriterioSegmentacao(request.criterioSegmentacao());
        campanha.setDesconto(request.desconto());
        aplicarPadroes(campanha, request.classeMinima(), request.dataInicio(), request.dataFim(), request.ativa(),
                request.idadeMinima(), request.idadeMaxima(), request.perfilCliente());
        validar(campanha);
        return campanhaFidelidadeMapper.toModel(campanha);
    }

    @Transactional
    public void delete(Long id) {
        getCampanhaFidelidadeOrElseThrow(id);
        campanhaFidelidadeRepository.deleteById(id);
    }

    private void aplicarPadroes(CampanhaFidelidade campanha, ClasseFidelidade classeMinima,
                                LocalDate dataInicio, LocalDate dataFim, Boolean ativa,
                                Integer idadeMinima, Integer idadeMaxima, String perfilCliente) {
        campanha.setClasseMinima(classeMinima == null ? ClasseFidelidade.SEM_CLASSE : classeMinima);
        campanha.setDataInicio(dataInicio == null ? LocalDate.now() : dataInicio);
        campanha.setDataFim(dataFim == null ? campanha.getDataInicio() : dataFim);
        campanha.setAtiva(ativa == null || ativa);
        campanha.setIdadeMinima(idadeMinima);
        campanha.setIdadeMaxima(idadeMaxima);
        campanha.setPerfilCliente(normalizarPerfil(perfilCliente));
    }

    private void validar(CampanhaFidelidade campanha) {
        if (campanha.getDesconto() == null || campanha.getDesconto() < 0 || campanha.getDesconto() > 0.50) {
            throw new IllegalArgumentException("O desconto da campanha deve estar entre 0 e 50%");
        }
        if (campanha.getDataFim().isBefore(campanha.getDataInicio())) {
            throw new IllegalArgumentException("A data final da campanha nao pode ser anterior a data inicial");
        }
        if (campanha.getIdadeMinima() != null && campanha.getIdadeMaxima() != null
                && campanha.getIdadeMinima() > campanha.getIdadeMaxima()) {
            throw new IllegalArgumentException("A idade minima nao pode ser maior que a idade maxima");
        }
    }

    private String normalizarPerfil(String perfil) {
        return perfil == null || perfil.isBlank() ? null : perfil.trim().toUpperCase();
    }

    private CampanhaFidelidade getCampanhaFidelidadeOrElseThrow(Long id) {
        return campanhaFidelidadeRepository.findById(id)
                .orElseThrow(() -> new CampanhaFidelidadeNotFoundException(
                        "CampanhaFidelidade nao encontrada com id: " + id));
    }
}
