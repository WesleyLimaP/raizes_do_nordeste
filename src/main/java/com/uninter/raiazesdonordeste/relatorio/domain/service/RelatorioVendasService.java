package com.uninter.raiazesdonordeste.relatorio.domain.service;

import com.uninter.raiazesdonordeste.core.exceptions.InvalidDateRangeException;
import com.uninter.raiazesdonordeste.relatorio.api.model.dto.*;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RelatorioVendasService {
    private final NamedParameterJdbcTemplate jdbc;

    public RelatorioVendasService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public ResumoVendasDto resumo(VendasFiltro f) {
        validar(f);
        Map<String, Object> params = params(f);
        String where = filtros(f, params, false);
        Map<String, Object> r = jdbc.queryForMap(
                "select coalesce(sum(p.subtotal),0) bruto, coalesce(sum(p.valor_desconto),0) descontos, " +
                "coalesce(sum(p.valor_total),0) liquido, count(p.id) pedidos " +
                "from tb_pedido p join tb_unidade u on u.id=p.unidade_id where " + where, params);
        Map<String, Object> itens = jdbc.queryForMap(
                "select coalesce(sum(i.quantidade),0) itens from tb_item_pedido i " +
                "join tb_pedido p on p.id=i.pedido_id join tb_produto pr on pr.id=i.produto_id " +
                "join tb_unidade u on u.id=p.unidade_id where " + filtros(f, params, true), params);
        BigDecimal bruto = decimal(r.get("bruto"));
        BigDecimal descontos = decimal(r.get("descontos"));
        BigDecimal liquido = decimal(r.get("liquido"));
        long pedidos = number(r.get("pedidos"));
        return new ResumoVendasDto(bruto, descontos, liquido, pedidos,
                pedidos == 0 ? BigDecimal.ZERO : liquido.divide(BigDecimal.valueOf(pedidos), 2, RoundingMode.HALF_UP),
                number(itens.get("itens")));
    }

    public List<VendasPorUnidadeDto> porUnidade(VendasFiltro f) {
        validar(f);
        Map<String, Object> params = params(f);
        return jdbc.query("select u.id unidade_id, u.nome unidade, count(p.id) pedidos, " +
                "coalesce(sum(p.valor_total),0) total_liquido from tb_pedido p " +
                "join tb_unidade u on u.id=p.unidade_id where " + filtros(f, params, false) +
                " group by u.id,u.nome order by total_liquido desc",
                params, (rs, n) -> new VendasPorUnidadeDto(rs.getLong("unidade_id"), rs.getString("unidade"),
                        rs.getLong("pedidos"), rs.getBigDecimal("total_liquido")));
    }

    public List<VendasPorRegiaoDto> porRegiao(VendasFiltro f) {
        validar(f);
        Map<String, Object> params = params(f);
        return jdbc.query("select u.regiao, count(p.id) pedidos, coalesce(sum(p.valor_total),0) total_liquido " +
                "from tb_pedido p join tb_unidade u on u.id=p.unidade_id where " + filtros(f, params, false) +
                " group by u.regiao order by total_liquido desc",
                params, (rs, n) -> new VendasPorRegiaoDto(rs.getString("regiao"), rs.getLong("pedidos"),
                        rs.getBigDecimal("total_liquido")));
    }

    public List<ProdutoMaisVendidoDto> produtosMaisVendidos(VendasFiltro f, int limite) {
        validar(f);
        int safeLimit = Math.max(1, Math.min(limite, 100));
        Map<String, Object> params = params(f);
        params.put("limite", safeLimit);
        return jdbc.query("select pr.id produto_id, pr.nome produto, pr.categoria, sum(i.quantidade) quantidade, " +
                "coalesce(sum(i.quantidade * i.preco_unitario),0) faturamento from tb_item_pedido i " +
                "join tb_pedido p on p.id=i.pedido_id join tb_produto pr on pr.id=i.produto_id " +
                "join tb_unidade u on u.id=p.unidade_id where " + filtros(f, params, true) +
                " group by pr.id,pr.nome,pr.categoria order by quantidade desc, faturamento desc limit :limite",
                params, (rs, n) -> new ProdutoMaisVendidoDto(rs.getLong("produto_id"), rs.getString("produto"),
                        rs.getString("categoria"), rs.getLong("quantidade"), rs.getBigDecimal("faturamento")));
    }

    public List<VendasPorCategoriaDto> porCategoria(VendasFiltro f) {
        validar(f);
        Map<String, Object> params = params(f);
        return jdbc.query("select pr.categoria, sum(i.quantidade) quantidade, " +
                "coalesce(sum(i.quantidade * i.preco_unitario),0) faturamento from tb_item_pedido i " +
                "join tb_pedido p on p.id=i.pedido_id join tb_produto pr on pr.id=i.produto_id " +
                "join tb_unidade u on u.id=p.unidade_id where " + filtros(f, params, true) +
                " group by pr.categoria order by faturamento desc",
                params, (rs, n) -> new VendasPorCategoriaDto(rs.getString("categoria"), rs.getLong("quantidade"),
                        rs.getBigDecimal("faturamento")));
    }

    public List<VendasPorCanalDto> porCanal(VendasFiltro f) {
        validar(f);
        Map<String, Object> params = params(f);
        return jdbc.query("select p.canal, count(p.id) pedidos, coalesce(sum(p.valor_total),0) total_liquido " +
                "from tb_pedido p join tb_unidade u on u.id=p.unidade_id where " + filtros(f, params, false) +
                " group by p.canal order by total_liquido desc",
                params, (rs, n) -> new VendasPorCanalDto(rs.getString("canal"), rs.getLong("pedidos"),
                        rs.getBigDecimal("total_liquido")));
    }

    public List<EvolucaoVendasDto> evolucao(VendasFiltro f, String agrupamento) {
        validar(f);
        String trunc = switch (agrupamento == null ? "DIA" : agrupamento.trim().toUpperCase()) {
            case "DIA" -> "day";
            case "SEMANA" -> "week";
            case "MES", "MÊS" -> "month";
            default -> throw new IllegalArgumentException("agrupamento deve ser DIA, SEMANA ou MES");
        };
        Map<String, Object> params = params(f);
        params.put("trunc", trunc);
        return jdbc.query("select date_trunc(:trunc,p.data_hora_entrega)::date periodo, count(p.id) pedidos, " +
                "coalesce(sum(p.valor_total),0) total_liquido from tb_pedido p join tb_unidade u on u.id=p.unidade_id " +
                "where " + filtros(f, params, false) +
                " group by periodo order by periodo",
                params, (rs, n) -> new EvolucaoVendasDto(rs.getDate("periodo").toLocalDate(),
                        rs.getLong("pedidos"), rs.getBigDecimal("total_liquido")));
    }

    public List<VendasPorHoraDto> porHora(VendasFiltro f) {
        validar(f);
        Map<String, Object> params = params(f);
        return jdbc.query("select extract(hour from p.data_hora_entrega)::int hora, count(p.id) pedidos, " +
                "coalesce(sum(p.valor_total),0) total_liquido from tb_pedido p join tb_unidade u on u.id=p.unidade_id " +
                "where " + filtros(f, params, false) +
                " group by hora order by hora",
                params, (rs, n) -> new VendasPorHoraDto(rs.getInt("hora"), rs.getLong("pedidos"),
                        rs.getBigDecimal("total_liquido")));
    }

    public RelatorioFidelidadeDto fidelidade(VendasFiltro f) {
        validar(f);
        Map<String, Object> params = params(f);
        String where = filtros(f, params, false);
        Map<String, Object> r = jdbc.queryForMap(
                "select count(distinct case when c.id is not null then p.cliente_id end) clientes_fidelidade, " +
                "count(distinct case when p.origem_desconto in ('CLASSE','CAMPANHA') then p.id end) pedidos_desconto, " +
                "coalesce(sum(case when p.origem_desconto in ('CLASSE','CAMPANHA') then p.valor_desconto else 0 end),0) descontos_fidelidade, " +
                "coalesce((select sum(m.quantidade) from tb_movimento_pontos m join tb_pedido mp on mp.id=m.pedido_id " +
                "join tb_unidade mu on mu.id=mp.unidade_id where m.tipo='CREDITO' and " +
                filtrosComAlias(f, params, "mp", "mu", false)),0) pontos_creditados " +
                "from tb_pedido p join tb_unidade u on u.id=p.unidade_id " +
                "left join tb_conta_fidelidade c on c.cliente_id=p.cliente_id where " + where, params);
        return new RelatorioFidelidadeDto(number(r.get("clientes_fidelidade")), number(r.get("pedidos_desconto")),
                decimal(r.get("descontos_fidelidade")), number(r.get("pontos_creditados")));
    }

    private Map<String, Object> params(VendasFiltro f) {
        Map<String, Object> p = new HashMap<>();
        p.put("inicio", f.dataInicio());
        p.put("fim", f.dataFim());
        return p;
    }

    private String filtros(VendasFiltro f, Map<String, Object> params, boolean itemJoin) {
        return filtrosComAlias(f, params, "p", "u", itemJoin);
    }

    private String filtrosComAlias(VendasFiltro f, Map<String, Object> params, String pedidoAlias,
            String unidadeAlias, boolean itemJoin) {
        StringBuilder w = new StringBuilder(pedidoAlias + ".status='ENTREGUE' and " + pedidoAlias +
                ".data_hora_entrega >= :inicio and " + pedidoAlias +
                ".data_hora_entrega < cast(:fim as date) + interval '1 day'");
        if (f.unidadeId() != null) {
            w.append(" and ").append(pedidoAlias).append(".unidade_id=:unidadeId");
            params.put("unidadeId", f.unidadeId());
        }
        if (f.regiao() != null && !f.regiao().isBlank()) {
            w.append(" and ").append(unidadeAlias).append(".regiao=:regiao");
            params.put("regiao", f.regiao());
        }
        if (f.canal() != null && !f.canal().isBlank()) {
            w.append(" and ").append(pedidoAlias).append(".canal=:canal");
            params.put("canal", f.canal());
        }
        if (f.produtoId() != null) {
            if (itemJoin) w.append(" and pr.id=:produtoId");
            else w.append(" and exists (select 1 from tb_item_pedido fp where fp.pedido_id=")
                    .append(pedidoAlias).append(".id and fp.produto_id=:produtoId)");
            params.put("produtoId", f.produtoId());
        }
        if (f.categoria() != null && !f.categoria().isBlank()) {
            if (itemJoin) w.append(" and pr.categoria=:categoria");
            else w.append(" and exists (select 1 from tb_item_pedido fc join tb_produto fp on fp.id=fc.produto_id " +
                    "where fc.pedido_id=").append(pedidoAlias).append(".id and fp.categoria=:categoria)");
            params.put("categoria", f.categoria());
        }
        return w.toString();
    }

    private void validar(VendasFiltro f) {
        if (f == null || f.dataInicio() == null || f.dataFim() == null ||
                f.dataFim().isBefore(f.dataInicio()) ||
                ChronoUnit.DAYS.between(f.dataInicio(), f.dataFim()) > 366) {
            throw new InvalidDateRangeException("dataInicio e dataFim sao obrigatorios e devem cobrir no maximo 366 dias");
        }
    }

    private long number(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }

    private BigDecimal decimal(Object value) {
        return value == null ? BigDecimal.ZERO : (BigDecimal) value;
    }
}
