# Fidelidade e relatórios de vendas

## Regras implementadas

| Regra | Implementação |
|---|---|
| RN-01 | Pontos são processados no evento de pedido entregue. |
| RN-02 | Um crédito de 1 ponto por pedido entregue. |
| RN-03 | Saldo limitado a 100 pontos. |
| RN-04 | `SEM_CLASSE` 0–49, `PRATA` 50–99, `OURO` 100. |
| RN-05 | Não existe débito automático por resgate; descontos são aplicados no pedido. |
| RN-06 | Job diário e expiração no momento em que completam quatro meses de inatividade. |
| RN-07 | Campanhas possuem classe mínima, vigência, ativo e desconto limitado a 50%. |
| RN-08 | É aplicado o maior desconto entre classe e campanha, sem acumulação. |
| RN-09 | Valores do pedido são congelados em `AGUARDANDO_PAGAMENTO`. |
| RN-10 | Índice único parcial impede crédito duplicado por pedido. |
| RN-11 | Movimentos formam o livro-razão dos pontos e podem ser consultados por conta. |
| RN-12 | Venda é pedido `ENTREGUE`, pela data/hora de entrega. |
| RN-13 | Campanhas exigem consentimento MARKETING vigente. |
| RN-14 | Descontos, classes e expirações publicam auditoria sem dados pessoais. |

## Endpoints de fidelidade

- `GET /clientes/{id}/conta-fidelidade`
- `GET /clientes/{id}/campanhas-fidelidade`
- `GET /contas-fidelidade`
- `GET /contas-fidelidade/{id}`
- `POST /contas-fidelidade`
- `PUT /contas-fidelidade/{id}`
- `DELETE /contas-fidelidade/{id}`
- `GET /campanhas-fidelidade`
- `GET /campanhas-fidelidade/{id}`
- `POST /campanhas-fidelidade`
- `PUT /campanhas-fidelidade/{id}`
- `DELETE /campanhas-fidelidade/{id}`
- `GET /movimentos-pontos`
- `GET /movimentos-pontos/{id}`
- `GET /movimentos-pontos/contas/{contaFidelidadeId}`
- `POST /movimentos-pontos`
- `PUT /movimentos-pontos/{id}`
- `DELETE /movimentos-pontos/{id}`

As campanhas aceitam `classeMinima`, `dataInicio`, `dataFim` e `ativa`. Quando omitidos, são aplicados padrões seguros pelo serviço.

## Relatórios de vendas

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

## Banco e integridade

- A migração normaliza o nome da tabela de conta para `tb_conta_fidelidade`, compatibilizando a criação original com o mapeamento JPA.
- A conta possui versão otimista e limite de 0 a 100 pontos.
- O crédito por pedido possui índice único parcial.
- O movimento registra o pedido de origem quando aplicável.
- O CPF do cliente é protegido por conversor AES-GCM.

## Pendências fora deste módulo

- Controle de acesso por papel e por unidade.
- Cobertura de integração para agregações de relatório.
- Cobertura de integração para webhook de pagamentos.
- Testes de carga e observabilidade de produção.

## Segmentação por idade e perfil

Clientes possuem um perfil opcional e data de nascimento. Campanhas podem informar:

- `idadeMinima`;
- `idadeMaxima`;
- `perfilCliente`.

A campanha só é elegível quando o cliente atende todos os critérios informados, além da classe mínima, vigência, status ativo e consentimento de marketing. A ausência de um critério significa que ele não restringe a campanha. Idade é calculada na data do pedido e o perfil é comparado sem diferenciação entre maiúsculas e minúsculas.

## Tratamento de falhas Stripe

O módulo trata os seguintes eventos:

- `checkout.session.completed`;
- `checkout.session.async_payment_succeeded`;
- `checkout.session.async_payment_failed`;
- `checkout.session.expired`;
- `payment_intent.payment_failed`;
- `charge.refunded`.

Estados locais possíveis: `PENDENTE`, `APROVADO`, `FALHO`, `EXPIRADO` e `ESTORNADO`.

Eventos repetidos são ignorados quando já processados. Falhas de criação de checkout são registradas sem cancelar automaticamente o pedido, permitindo nova tentativa. Falhas definitivas e expiração cancelam o pedido somente quando ele ainda está em `AGUARDANDO_PAGAMENTO`. Um pagamento aprovado ou estornado nunca é rebaixado por evento atrasado.
