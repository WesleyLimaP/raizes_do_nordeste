package com.uninter.raiazesdonordeste.relatorio.api.controller;
import com.uninter.raiazesdonordeste.relatorio.api.model.dto.*; import com.uninter.raiazesdonordeste.relatorio.domain.service.RelatorioVendasService; import org.springframework.web.bind.annotation.*; import java.time.LocalDate;
@RestController @RequestMapping("/relatorios/vendas")
public class RelatorioVendasController {
 private final RelatorioVendasService service; public RelatorioVendasController(RelatorioVendasService service){this.service=service;}
 @GetMapping("/resumo") public ResumoVendasDto resumo(@RequestParam LocalDate dataInicio,@RequestParam LocalDate dataFim,@RequestParam(required=false) Long unidadeId,@RequestParam(required=false) String regiao,@RequestParam(required=false) String canal,@RequestParam(required=false) Long produtoId,@RequestParam(required=false) String categoria){return service.resumo(new VendasFiltro(dataInicio,dataFim,unidadeId,regiao,canal,produtoId,categoria));}
}
