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
public class RespostaAuthEmpresaDTO {
    private Long empresaId;
    private String nomeFantasia;
    private String razaoSocial;
    private String cnpj;
    private String email;
    private String ramoAtuacao;
    private String token;
    @Builder.Default
    private String tipo = "Bearer";
    private String mensagem;
}
