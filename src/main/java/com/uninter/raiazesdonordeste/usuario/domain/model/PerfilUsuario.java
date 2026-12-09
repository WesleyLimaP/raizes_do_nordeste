package com.uninter.raiazesdonordeste.usuario.domain.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Perfis funcionais previstos para autenticação e autorização.
 *
 * Os códigos dos quatro primeiros perfis preservam os valores já usados em
 * tb_papel. A conversão para ROLE_* fica centralizada para a futura camada
 * Spring Security.
 */
public enum PerfilUsuario {
    ADMIN("Administrador", "ADMIN"),
    GERENTE("Gerente de unidade", "GERENTE"),
    ATENDENTE("Atendente", "ATENDENTE"),
    COZINHEIRO("Cozinheiro", "COZINHEIRO"),
    ESTOQUISTA("Estoquista", "ESTOQUISTA"),
    CLIENTE("Cliente", "CLIENTE");

    private final String descricao;
    private final String codigo;

    PerfilUsuario(String descricao, String codigo) {
        this.descricao = descricao;
        this.codigo = codigo;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getAuthority() {
        return "ROLE_" + codigo;
    }

    public static Optional<PerfilUsuario> fromCodigo(String valor) {
        if (valor == null || valor.isBlank()) {
            return Optional.empty();
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(perfil -> perfil.codigo.equals(normalizado) || perfil.name().equals(normalizado))
                .findFirst();
    }

    public static PerfilUsuario fromCodigoObrigatorio(String valor) {
        return fromCodigo(valor)
                .orElseThrow(() -> new IllegalArgumentException("Perfil de usuario desconhecido: " + valor));
    }
}
