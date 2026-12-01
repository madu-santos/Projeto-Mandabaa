package com.mandabaa.empresa.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SolicitacaoLoteDTO {
    private Long empresaId;
    private String empresaNome;
    private String pontoColeta;
    private Double pesoKg;
    private LocalDate dataPrevista;
    private String transportadora;
}
