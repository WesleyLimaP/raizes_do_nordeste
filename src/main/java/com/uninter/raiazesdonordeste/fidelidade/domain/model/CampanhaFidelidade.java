package com.uninter.raiazesdonordeste.fidelidade.domain.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDate;

@Data
@Entity
@Table(name = "tb_campanha_fidelidade")
public class CampanhaFidelidade {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String criterioSegmentacao;
    private Double desconto;
    @Enumerated(EnumType.STRING)
    private ClasseFidelidade classeMinima;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private boolean ativa;
    private Integer idadeMinima;
    private Integer idadeMaxima;
    private String perfilCliente;
}
