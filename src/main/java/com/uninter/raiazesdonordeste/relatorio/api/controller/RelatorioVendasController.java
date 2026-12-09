package com.uninter.raiazesdonordeste.relatorio.api.controller;

import com.uninter.raiazesdonordeste.relatorio.api.model.dto.*;
import com.uninter.raiazesdonordeste.relatorio.domain.service.RelatorioVendasService;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/relatorios/vendas")
public class RelatorioVendasController {
    private final RelatorioVendasService service;

    public RelatorioVendasController(RelatorioVendasService service) {
        this.service = service;
    }

    @GetMapping("/resumo")
    public ResumoVendasDto resumo(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) String regiao,
            @RequestParam(required = false) String canal, @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) String categoria) {
        return service.resumo(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria));
    }

    @GetMapping("/por-unidade")
    public List<VendasPorUnidadeDto> porUnidade(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) String regiao,
            @RequestParam(required = false) String canal, @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) String categoria) {
        return service.porUnidade(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria));
    }

    @GetMapping("/por-regiao")
    public List<VendasPorRegiaoDto> porRegiao(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) String regiao,
            @RequestParam(required = false) String canal, @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) String categoria) {
        return service.porRegiao(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria));
    }

    @GetMapping("/produtos-mais-vendidos")
    public List<ProdutoMaisVendidoDto> produtosMaisVendidos(@RequestParam LocalDate dataInicio,
            @RequestParam LocalDate dataFim, @RequestParam(defaultValue = "10") int limite,
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) String regiao,
            @RequestParam(required = false) String canal, @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) String categoria) {
        return service.produtosMaisVendidos(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria), limite);
    }

    @GetMapping("/por-categoria")
    public List<VendasPorCategoriaDto> porCategoria(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) String regiao,
            @RequestParam(required = false) String canal, @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) String categoria) {
        return service.porCategoria(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria));
    }

    @GetMapping("/por-canal")
    public List<VendasPorCanalDto> porCanal(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) String regiao,
            @RequestParam(required = false) String canal, @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) String categoria) {
        return service.porCanal(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria));
    }

    @GetMapping("/evolucao")
    public List<EvolucaoVendasDto> evolucao(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
            @RequestParam(defaultValue = "DIA") String agrupamento, @RequestParam(required = false) Long unidadeId,
            @RequestParam(required = false) String regiao, @RequestParam(required = false) String canal,
            @RequestParam(required = false) Long produtoId, @RequestParam(required = false) String categoria) {
        return service.evolucao(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria), agrupamento);
    }

    @GetMapping("/por-hora")
    public List<VendasPorHoraDto> porHora(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) String regiao,
            @RequestParam(required = false) String canal, @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) String categoria) {
        return service.porHora(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria));
    }

    @GetMapping("/fidelidade")
    public RelatorioFidelidadeDto fidelidade(@RequestParam LocalDate dataInicio, @RequestParam LocalDate dataFim,
            @RequestParam(required = false) Long unidadeId, @RequestParam(required = false) String regiao,
            @RequestParam(required = false) String canal, @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) String categoria) {
        return service.fidelidade(filtro(dataInicio, dataFim, unidadeId, regiao, canal, produtoId, categoria));
    }

    private VendasFiltro filtro(LocalDate inicio, LocalDate fim, Long unidadeId, String regiao, String canal,
            Long produtoId, String categoria) {
        return new VendasFiltro(inicio, fim, unidadeId, regiao, canal, produtoId, categoria);
    }
}
