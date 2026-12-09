package com.uninter.raiazesdonordeste.pedido.domain.model;

public enum StatusPedido {
    CRIADO(1),
    AGUARDANDO_PAGAMENTO(2),
    CONFIRMADO(3),
    EM_PREPARO(4),
    PRONTO(5),
    ENTREGUE(6),
    CANCELADO(7),
    ESTORNADO(8);

    private final int indice;

    StatusPedido(int indice) {
        this.indice = indice;
    }

    public static boolean Isnext(StatusPedido statusAtual, StatusPedido statusFuturo) {
        if (statusAtual == null || statusFuturo == null) return false;
        if (statusAtual == statusFuturo) return true;
        if (statusAtual == CANCELADO || statusAtual == ESTORNADO) return false;
        if (statusFuturo == ESTORNADO) {
            return statusAtual == CONFIRMADO || statusAtual == EM_PREPARO
                    || statusAtual == PRONTO || statusAtual == ENTREGUE;
        }
        if (statusAtual == ENTREGUE) return false;
        if (statusFuturo == CANCELADO) return true;
        return statusFuturo.getIndice() - statusAtual.getIndice() == 1;
    }

    private int getIndice() {
        return this.indice;
    }
}
