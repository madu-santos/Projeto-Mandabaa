package com.mandabaa.pontos.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Ponto de coleta pronto para exibição (US02). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PontoColetaDTO {

    private Long id;
    private String nome;
    private String endereco;
    private String bairro;
    private String cidade;
    private String cep;

    /** Nulo na busca manual, pois não há localização do usuário. */
    private Double distanciaKm;

    private String horarioFuncionamento;
    private String condicoesRecebimento;
    private String limiteEntrega;

    /** ABERTO, FECHADO ou INDISPONIVEL. */
    private String statusFuncionamento;

    private Boolean verificado;
    private LocalDate dataVerificacao;
    private String origemDados;
    private LocalDate dataAtualizacao;
    private Boolean dadosDesatualizados;

    /** Itens auditados e confirmados (US08). */
    private String itensVerificados;

    /** Órgão ou entidade que realizou a auditoria (US08). */
    private String responsavelVerificacao;

    /** Canal oficial para suporte ou relato de divergências (US08). */
    private String canalContato;

    /** Significado e contexto da situação da verificação (US08). */
    private String significadoVerificacao;

    /** Link para um aplicativo de navegação. */
    private String linkRota;
}
