package com.mandabaa.empresa.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoteColetaDTO {
    private Long id;
    private String empresaNome;
    private String pontoColeta;
    private Double pesoKg;
    private LocalDate dataSolicitacao;
    private LocalDate dataPrevista;
    private String transportadora;
    private String status;
}
