package com.mandabaa.parceiros.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CadastroEmpresaDTO {

    @NotBlank(message = "Informe o nome da empresa.")
    @Size(max = 140)
    private String nome;

    @NotBlank(message = "Informe o e-mail da empresa.")
    @Email(message = "Informe um e-mail válido.")
    @Size(max = 160)
    private String email;

    @Size(max = 18)
    private String cnpj;
}
