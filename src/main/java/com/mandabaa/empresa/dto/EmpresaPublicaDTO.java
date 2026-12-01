package com.mandabaa.empresa.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpresaPublicaDTO {
    private Long id;
    private String nomeFantasia;
    private String ramoAtuacao;
    private String descricao;
    private Integer totalOfertasDisponiveis;
    private Double totalPetViabilizadoKg;
}
