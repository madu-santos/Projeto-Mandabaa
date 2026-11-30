package com.mandabaa.seguranca;

import com.mandabaa.usuarios.entidade.Perfil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.io.Serializable;

/**
 * Representa os dados essenciais do usuário autenticado disponíveis no SecurityContext.
 */
@Getter
@AllArgsConstructor
@Builder
public class UsuarioAutenticado implements Serializable {
    private final Long id;
    private final String email;
    private final String nome;
    private final Perfil perfil;
}
