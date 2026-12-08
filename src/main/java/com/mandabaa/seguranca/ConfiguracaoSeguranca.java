package com.mandabaa.seguranca;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

/**
 * Configuração de segurança central do Mandabaa (Spring Boot 3 + Spring Security + JWT).
 * - Criptografia de senhas com BCrypt.
 * - Stateless via JWT.
 * - Proteção por perfis (USUARIO vs EMPRESA).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class ConfiguracaoSeguranca {

    private static final String MENSAGEM_NAO_AUTORIZADO = "Acesso não autorizado. Token JWT ausente ou inválido.";
    private static final String MENSAGEM_ACESSO_NEGADO = "Acesso negado. Seu perfil não tem permissão para acessar este recurso.";
    private static final String TEMPLATE_RESPOSTA_ERRO_JSON = "{\"status\":\"ERRO\",\"mensagem\":\"%s\"}";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public FiltroAutenticacaoJwt filtroAutenticacaoJwt(ProvedorTokenJwt provedorTokenJwt) {
        return new FiltroAutenticacaoJwt(provedorTokenJwt);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            FiltroAutenticacaoJwt filtroAutenticacaoJwt,
            @org.springframework.beans.factory.annotation.Value("${mandabaa.coletas.registro-pelo-cidadao:false}")
            boolean registroDeColetaPeloCidadao) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    // Registrar entrega credita pontos: sem um perfil de ponto de coleta, fica fechado por padrão
                    if (!registroDeColetaPeloCidadao) {
                        auth.requestMatchers(HttpMethod.POST, "/api/coletas/**").denyAll();
                    }
                    auth
                        // 1. Rotas públicas de autenticação (Cidadão e Empresa)
                        .requestMatchers("/api/auth/**", "/api/empresa/auth/**").permitAll()

                        // 2. Rotas públicas da US02 e US08 (Pontos de Coleta), Catálogo de Ofertas e Listagem Pública de Empresas
                        .requestMatchers(HttpMethod.GET, "/api/pontos/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/ofertas/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/empresas").permitAll()

                        // 3. Cadastro antigo de empresas, sem senha: fechado (o cadastro usa /api/empresa/auth/cadastro)
                        .requestMatchers(HttpMethod.POST, "/api/empresas").denyAll()

                        // 4. Recursos estáticos da aplicação (frontend)
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/empresa.html",
                                "/*.css",
                                "/*.js",
                                "/favicon.ico",
                                "/favicon.svg",
                                "/error"
                        ).permitAll()

                        // 5. Rotas administrativas / gestão de ofertas, portal da empresa e confirmação de resgates/cashback (Perfil EMPRESA)
                        // A rota antiga de ofertas não identifica o dono: escrita bloqueada (a tela usa /api/empresa/ofertas)
                        .requestMatchers(HttpMethod.POST, "/api/empresas/*/ofertas/**").denyAll()
                        .requestMatchers(HttpMethod.PUT, "/api/empresas/*/ofertas/**").denyAll()
                        .requestMatchers(HttpMethod.PATCH, "/api/empresas/*/ofertas/**").denyAll()
                        .requestMatchers("/api/empresas/**").hasRole("EMPRESA")
                        .requestMatchers("/api/empresa/**").hasRole("EMPRESA")
                        .requestMatchers(HttpMethod.GET, "/api/resgates/cashback/**").hasRole("EMPRESA")
                        .requestMatchers(HttpMethod.PATCH, "/api/resgates/**").hasRole("EMPRESA")

                        // 6. Demais rotas de coletas, carteira e resgate exigem autenticação
                        .requestMatchers(
                                "/api/carteira/**",
                                "/api/coletas/**",
                                "/api/resgates/**"
                        ).authenticated()

                        // 7. Qualquer outra rota deve estar autenticada
                        .anyRequest().authenticated();
                })
                .exceptionHandling(excecoes -> excecoes
                        .authenticationEntryPoint((request, response, authException) ->
                                responderErroJson(response, HttpServletResponse.SC_UNAUTHORIZED, MENSAGEM_NAO_AUTORIZADO))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                responderErroJson(response, HttpServletResponse.SC_FORBIDDEN, MENSAGEM_ACESSO_NEGADO))
                )
                .addFilterBefore(filtroAutenticacaoJwt, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static void responderErroJson(HttpServletResponse response, int statusHttp, String mensagem) throws IOException {
        response.setStatus(statusHttp);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
        response.getWriter().write(String.format(TEMPLATE_RESPOSTA_ERRO_JSON, mensagem));
    }
}
