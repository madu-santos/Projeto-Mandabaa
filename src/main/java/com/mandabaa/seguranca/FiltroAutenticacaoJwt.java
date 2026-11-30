package com.mandabaa.seguranca;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtro interceptador que autentica requisições com base no Bearer Token JWT (Sprint 6).
 */
@RequiredArgsConstructor
public class FiltroAutenticacaoJwt extends OncePerRequestFilter {

    private static final String PREFIXO_BEARER = "Bearer ";
    private static final String CABECALHO_AUTHORIZATION = "Authorization";
    private static final String PREFIXO_ROLE = "ROLE_";

    private final ProvedorTokenJwt provedorTokenJwt;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String token = extrairToken(request);

        if (token != null && provedorTokenJwt.validarToken(token)) {
            autenticarUsuarioNoContexto(token);
        }

        filterChain.doFilter(request, response);
    }

    private void autenticarUsuarioNoContexto(String token) {
        UsuarioAutenticado usuario = provedorTokenJwt.extrairUsuario(token);

        List<SimpleGrantedAuthority> autoridades = List.of(
                new SimpleGrantedAuthority(PREFIXO_ROLE + usuario.getPerfil().name())
        );

        UsernamePasswordAuthenticationToken autenticacao = new UsernamePasswordAuthenticationToken(
                usuario,
                null,
                autoridades
        );

        SecurityContextHolder.getContext().setAuthentication(autenticacao);
    }

    private String extrairToken(HttpServletRequest request) {
        String cabecalho = request.getHeader(CABECALHO_AUTHORIZATION);
        if (cabecalho != null && cabecalho.startsWith(PREFIXO_BEARER)) {
            return cabecalho.substring(PREFIXO_BEARER.length()).trim();
        }
        return null;
    }
}
