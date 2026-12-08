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
public class RelatorioEsgDTO {
    private Long empresaId;
    private String nomeFantasia;
    private String razaoSocial;
    private String cnpj;
    private String codigoAutenticidadeCertificado;
    private LocalDate dataEmissao;

    // Métricas ecológicas exclusivas da empresa
    private Double totalPetRecolhidoKg;
    private Double petViaBeneficiosKg;
    private Double petViaLotesKg;
    private Double co2EvitadoKg;
    private Double energiaPoupadaKwh;
    private Double aguaEconomizadaLitros;
    private Double espacoAterroEvitadoM3;
    private Double equivalenteArvoresSalvas;

    // Atividades de cupons
    private Integer totalCuponsCadastrados;
    private Integer totalCuponsResgatados;
    private Integer totalCuponsValidados;
}
