# Fidelidade e relatórios de vendas

## Relatórios de vendas

Todos os endpoints abaixo usam dataInicio/dataFim obrigatórios (período inclusivo, máximo de 366 dias), filtros opcionais de unidade, região, canal, produto e categoria, e consideram somente pedidos ENTREGUE pela data/hora de entrega:

- GET /relatorios/vendas/resumo: bruto, descontos, líquido, pedidos, ticket médio e itens.
- GET /relatorios/vendas/por-unidade: pedidos e líquido por unidade.
- GET /relatorios/vendas/por-regiao: pedidos e líquido por região.
- GET /relatorios/vendas/produtos-mais-vendidos?limite=10: quantidade e faturamento por produto, com limite entre 1 e 100.
- GET /relatorios/vendas/por-categoria: quantidade e faturamento por categoria.
- GET /relatorios/vendas/por-canal: pedidos e líquido por canal.
- GET /relatorios/vendas/evolucao?agrupamento=DIA: evolução por dia, semana ou mês.
- GET /relatorios/vendas/por-hora: distribuição por hora da entrega.
- GET /relatorios/vendas/fidelidade: clientes com conta, pedidos com desconto de fidelidade, descontos e pontos creditados.

O resumo financeiro agrega pedidos separadamente dos itens, evitando multiplicar subtotal/total quando um pedido possui vários produtos. Filtros de produto e categoria usam existência do item nos indicadores financeiros e filtragem direta nos rankings de produtos/categorias.

## Regras de fidelidade

RN-01 a RN-14 permanecem implementadas conforme as regras do estudo: crédito na entrega, limite de saldo, classes, expiração, campanhas, maior desconto sem acumulação, consentimento, auditoria e livro-razão.

Campanhas também aceitam idadeMinima, idadeMaxima e perfilCliente. A elegibilidade exige todos os critérios informados, além de classe, vigência, status ativo e consentimento.

## Tratamento de falhas Stripe

São tratados checkout.session.completed, pagamentos assíncronos aprovados/recusados, sessão expirada, payment_intent.payment_failed e charge.refunded. Eventos repetidos são idempotentes; falhas permitem nova tentativa; eventos atrasados não rebaixam pagamentos aprovados ou estornados.

## Pendências fora deste módulo

- Controle de acesso por papel e por unidade.
- Cobertura de integração para agregações de relatório.
- Cobertura de integração para webhook de pagamentos.
- Testes de carga e observabilidade de produção.

## Perfis funcionais

O enum PerfilUsuario centraliza os perfis previstos para a futura autenticação e autorização:

- ADMIN: administração global do sistema;
- GERENTE: gestão de uma unidade;
- ATENDENTE: atendimento e operação de pedidos;
- COZINHEIRO: preparação e atualização da produção;
- ESTOQUISTA: controle de estoque e movimentações;
- CLIENTE: consulta de cardápio, pedidos, pagamentos e fidelidade.

Papel continua persistido com a coluna textual existente. O método getPerfil() converte o valor persistido para o enum, e getAuthority() produz o formato ROLE_ usado pelo Spring Security. Os dados de desenvolvimento também foram ampliados com COZINHEIRO e ESTOQUISTA.
