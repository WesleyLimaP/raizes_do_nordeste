package com.uninter.raiazesdonordeste.relatorio.domain.service;

import com.uninter.raiazesdonordeste.core.exceptions.InvalidDateRangeException;
import com.uninter.raiazesdonordeste.relatorio.api.model.dto.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import java.math.BigDecimal; import java.time.temporal.ChronoUnit; import java.util.*;

/** Exceção consciente à comunicação por Facade: relatórios executam agregações no banco. */
@Service
public class RelatorioVendasService {
 private final NamedParameterJdbcTemplate jdbc;
 public RelatorioVendasService(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
 public ResumoVendasDto resumo(VendasFiltro f){ validar(f); StringBuilder sql=new StringBuilder("select coalesce(sum(p.subtotal),0) bruto, coalesce(sum(p.valor_desconto),0) descontos, coalesce(sum(p.valor_total),0) liquido, count(distinct p.id) pedidos, coalesce(sum(i.quantidade),0) itens from tb_pedido p left join tb_item_pedido i on i.pedido_id=p.id join tb_unidade u on u.id=p.unidade_id where p.status='ENTREGUE' and p.data_hora_entrega >= :inicio and p.data_hora_entrega < (:fim::date + interval '1 day')"); Map<String,Object> params=new HashMap<>(); params.put("inicio",f.dataInicio()); params.put("fim",f.dataFim()); if(f.unidadeId()!=null){sql.append(" and p.unidade_id=:unidadeId");params.put("unidadeId",f.unidadeId());} if(f.regiao()!=null&&!f.regiao().isBlank()){sql.append(" and u.regiao=:regiao");params.put("regiao",f.regiao());} if(f.canal()!=null&&!f.canal().isBlank()){sql.append(" and p.canal=:canal");params.put("canal",f.canal());} Map<String,Object> r=jdbc.queryForMap(sql.toString(),params); BigDecimal bruto=(BigDecimal)r.get("bruto"), desc=(BigDecimal)r.get("descontos"), liquido=(BigDecimal)r.get("liquido"); long pedidos=((Number)r.get("pedidos")).longValue(); return new ResumoVendasDto(bruto,desc,liquido,pedidos,pedidos==0?BigDecimal.ZERO:liquido.divide(BigDecimal.valueOf(pedidos),2,java.math.RoundingMode.HALF_UP),((Number)r.get("itens")).longValue()); }
 private void validar(VendasFiltro f){if(f==null||f.dataInicio()==null||f.dataFim()==null||f.dataFim().isBefore(f.dataInicio())||ChronoUnit.DAYS.between(f.dataInicio(),f.dataFim())>366)throw new InvalidDateRangeException("dataInicio e dataFim sao obrigatorios e devem cobrir no maximo 366 dias");}
}
