package com.mandabaa.usuarios.entidade;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Pessoa que entrega garrafas PET e acumula pontos (módulo "Usuários").
 * VERSÃO INICIAL do Dia 1: a Pessoa 3 (Banco de Dados) pode ajustar os campos se precisar.
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(unique = true)
    private String email;

    private String senha;

    @Column(unique = true)
    private String cpf;

    /** Pontos acumulados disponíveis na carteira (US01, US05 e US03). */
    @Column(name = "saldo_pontos", nullable = false)
    private Integer saldoPontos;

    /** Perfil de acesso: USUARIO ou EMPRESA. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Perfil perfil = Perfil.USUARIO;

    /** Impede que duas operações simultâneas sobrescrevam o mesmo registro. */
    @com.fasterxml.jackson.annotation.JsonIgnore
    @jakarta.persistence.Version
    @Column(name = "versao", nullable = false, columnDefinition = "bigint default 0")
    private Long versao;
}
