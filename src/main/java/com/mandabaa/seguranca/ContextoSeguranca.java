package com.mandabaa.seguranca;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Utilitário para obtenção segura dos dados do usuário atualmente autenticado na requisição.
 */
public final class ContextoSeguranca {

    private ContextoSeguranca() {
    }

    /** Retorna o usuário autenticado no contexto atual, se houver. */
    public static Optional<UsuarioAutenticado> getUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return Optional.of(usuario);
        }
        return Optional.empty();
    }

    /** Retorna o ID do usuário autenticado no contexto atual, ou vazio caso não autenticado. */
    public static Optional<Long> getUsuarioIdAutenticado() {
        return getUsuarioAutenticado().map(UsuarioAutenticado::getId);
    }
}
