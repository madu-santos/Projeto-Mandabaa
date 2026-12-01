package com.mandabaa.empresa.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RespostaValidacaoCupomDTO {
    private boolean valido;
    private String mensagem;
    private String codigoComprovante;
    private String tituloOferta;
    private String parceiro;
    private String tipo;
    private Integer pontosDescontados;
    private String situacaoAnterior;
    private String situacaoAtual;
    private LocalDateTime dataValidacao;
}
