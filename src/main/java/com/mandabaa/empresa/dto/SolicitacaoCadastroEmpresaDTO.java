package com.mandabaa.empresa.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SolicitacaoCadastroEmpresaDTO {
    private String nomeFantasia;
    private String razaoSocial;
    private String cnpj;
    private String email;
    private String senha;
    private String ramoAtuacao;
    private String descricao;
}
