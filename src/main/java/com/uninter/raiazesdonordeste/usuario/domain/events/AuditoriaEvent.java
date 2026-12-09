package com.uninter.raiazesdonordeste.usuario.domain.events;

public record AuditoriaEvent(
        String acao,
        String entidadeAfetada,
        String detalhes,
        Long usuarioId
) {
}
