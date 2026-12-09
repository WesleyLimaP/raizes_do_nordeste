# Fidelidade e relatórios de vendas

## Regras

| Regra | Implementação |
|---|---|
| RN-01 | Pontos são processados no evento de pedido entregue. |
| RN-02 | Um crédito de 1 ponto por pedido entregue. |
| RN-03 | Saldo limitado a 100; no teto não há movimento. |
| RN-04 | `SEM_CLASSE` 0–49, `PRATA` 50–99, `OURO` 100. |
| RN-05 | Pontos não são debitados por resgate. |
| RN-06 | Job diário e expiração preguiçosa após quatro meses completos. |
| RN-07 | Campanhas têm classe mínima, vigência, ativo e desconto até 50%. |
| RN-08 | Maior desconto entre classe e campanha, sem acumular. |
| RN-09 | Valores são congelados em `AGUARDANDO_PAGAMENTO`; Stripe usa o total congelado. |
| RN-10 | Índice único parcial impede crédito duplicado por pedido. |
| RN-11 | Movimentos são o livro-razão do saldo. |
| RN-12 | Venda é pedido `ENTREGUE`, pela data/hora de entrega. |
| RN-13 | Campanhas exigem consentimento MARKETING vigente. |
| RN-14 | Descontos, classes e expirações publicam auditoria sem dados pessoais. |

## Endpoints

`GET /clientes/{id}/conta-fidelidade` retorna pontos, classe, desconto atual, próxima classe, pontos faltantes, última compra, expiração quando aplicável e campanhas elegíveis.

Os endpoints de vendas usam período inclusivo obrigatório (`dataInicio`, `dataFim`, máximo de 366 dias), além de filtros opcionais de unidade, região, canal, produto e categoria:

- `GET /relatorios/vendas/resumo`
- `GET /relatorios/vendas/por-unidade`
- `GET /relatorios/vendas/por-regiao`
- `GET /relatorios/vendas/produtos-mais-vendidos?limite=10`
- `GET /relatorios/vendas/por-categoria`
- `GET /relatorios/vendas/por-canal`
- `GET /relatorios/vendas/evolucao?agrupamento=DIA`
- `GET /relatorios/vendas/por-hora`
- `GET /relatorios/vendas/fidelidade`

Exemplo de resumo: `{ "totalBruto": 100.00, "descontos": 5.00, "totalLiquido": 95.00, "pedidos": 2, "ticketMedio": 47.50, "itensVendidos": 3 }`.

## Migrations

- `V0025__allow_system_auditoria.sql`: permite auditoria de ações do sistema sem usuário.
- `V0026__fidelity_sales_fields.sql`: saldo, versão, última compra, movimentos idempotentes, campanhas, valores congelados e índices de venda.

## Decisões e pendências

Foi mantido `Double` nos DTOs legados de campanha para compatibilidade de API; o cálculo do desconto usa `BigDecimal`. O vínculo legado de campanhas por cliente continua no schema, mas a elegibilidade nova usa classe, vigência, ativo e consentimento. O controle de acesso por papel (matriz versus própria unidade) será ligado quando a segurança existir. Consultas agregadas de relatório e webhook de pagamentos falhos ainda precisam de cobertura/integração dedicada.
