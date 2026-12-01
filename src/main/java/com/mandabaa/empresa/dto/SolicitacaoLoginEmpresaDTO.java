package com.mandabaa.empresa.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SolicitacaoLoginEmpresaDTO {
    private String login; // email ou CNPJ
    private String senha;
}
