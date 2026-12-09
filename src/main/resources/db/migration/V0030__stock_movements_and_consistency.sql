alter table tb_estoque
    add column if not exists version bigint not null default 0;

alter table tb_estoque
    add constraint ck_estoque_quantidade_atual_non_negative
    check (quantidade_atual >= 0);

alter table tb_estoque
    add constraint ck_estoque_quantidade_minima_non_negative
    check (quantidade_minima >= 0);

create table if not exists tb_movimentacao_estoque (
    id bigint generated always as identity primary key,
    tipo varchar(30) not null,
    estoque_id bigint not null,
    unidade_id bigint not null,
    produto_id bigint not null,
    pedido_id bigint,
    quantidade integer not null,
    quantidade_anterior integer not null,
    quantidade_posterior integer not null,
    origem varchar(80) not null,
    data_hora timestamp not null,
    constraint fk_mov_estoque_estoque foreign key (estoque_id) references tb_estoque(id),
    constraint fk_mov_estoque_unidade foreign key (unidade_id) references tb_unidade(id),
    constraint fk_mov_estoque_produto foreign key (produto_id) references tb_produto(id),
    constraint ck_mov_estoque_quantidade_positive check (quantidade > 0),
    constraint ck_mov_estoque_quantidade_posterior_non_negative check (quantidade_posterior >= 0)
);

create index if not exists ix_mov_estoque_pedido_tipo
    on tb_movimentacao_estoque (pedido_id, tipo);
