package com.mandabaa.parceiros.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class OfertaCadastroDTO {

    @NotBlank(message = "Informe o nome da oferta.")
    @Size(max = 160)
    private String titulo;

    @NotBlank(message = "Informe a descrição da oferta.")
    private String descricao;

    @NotBlank(message = "Informe o tipo de benefício (DESCONTO ou CASHBACK).")
    private String tipo;

    @NotNull(message = "Informe o custo em pontos.")
    @Positive(message = "O custo em pontos deve ser maior que zero.")
    private Integer custoPontos;

    @NotNull(message = "Informe a quantidade disponível.")
    @PositiveOrZero(message = "A quantidade não pode ser negativa.")
    private Integer estoque;

    @NotNull(message = "Informe a data de validade.")
    private LocalDate validade;

    @NotBlank(message = "Informe as condições de utilização.")
    private String condicoes;

    private LocalDate inicioValidade;

    private Boolean promocional = false;

    private BigDecimal valorCashback;

    private BigDecimal percentualCashback;
}
