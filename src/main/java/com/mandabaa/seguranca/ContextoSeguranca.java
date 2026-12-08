package com.mandabaa.seguranca;

import com.mandabaa.usuarios.entidade.Perfil;
import org.springframework.security.access.AccessDeniedException;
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

    /**
     * Garante que um cidadão só acesse os próprios dados.
     * Sem usuário no contexto não há o que comparar: as rotas já exigem login no filtro de segurança.
     */
    public static void exigirProprioUsuario(Long usuarioId) {
        getUsuarioAutenticado().ifPresent(logado -> {
            if (usuarioId != null && (logado.getPerfil() != Perfil.USUARIO || !usuarioId.equals(logado.getId()))) {
                throw new AccessDeniedException("Acesso a dados de outro usuário.");
            }
        });
    }
}
