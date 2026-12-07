package com.mandabaa.empresa.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NovaOfertaDTO {
    private Long empresaId;
    private String parceiro;
    private String titulo;
    private String descricao;
    private String condicoes;
    private String tipo; // CUPOM ou CASHBACK
    private BigDecimal valorCashback;
    private Integer custoPontos;
    private Integer estoque;
    private LocalDate validade;
    private BigDecimal percentualCashback;
    private Boolean promocional;
    private LocalDate inicioValidade;
}
