package com.uninter.raiazesdonordeste.usuario.domain.model;

import jakarta.persistence.*;
import lombok.Data;

import java.util.Optional;

@Data
@Entity
@Table(name = "tb_papel")
public class Papel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String descricao;

    /**
     * Mantém a coluna textual existente e expõe o perfil tipado para a futura
     * camada de autenticação/autorização.
     */
    @Transient
    public PerfilUsuario getPerfil() {
        return PerfilUsuario.fromCodigo(descricao).orElse(null);
    }

    public void definirPerfil(PerfilUsuario perfil) {
        this.descricao = Optional.ofNullable(perfil)
                .map(PerfilUsuario::getCodigo)
                .orElse(null);
    }
}
