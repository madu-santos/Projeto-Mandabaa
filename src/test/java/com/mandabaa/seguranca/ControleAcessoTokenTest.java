package com.mandabaa.seguranca;

import com.mandabaa.parceiros.controlador.ControladorGestaoOfertas;
import com.mandabaa.parceiros.servico.ServicoGestaoOfertas;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TDD Fase RED — Controle de Acesso, Perfis (USUARIO vs EMPRESA) e Tokens JWT.
 * Pessoa 3 — Sprint 6.
 */
@WebMvcTest(controllers = ControladorGestaoOfertas.class)
@Import({ConfiguracaoSeguranca.class, ProvedorTokenJwt.class})
@ExtendWith(MockitoExtension.class)
@org.springframework.test.context.TestPropertySource(properties =
        "mandabaa.jwt.segredo=ChaveSuperSeguraMandabaaParaAssinaturaDeTokenJwtComMaisDe256Bits2026!")
class ControleAcessoTokenTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ServicoGestaoOfertas servicoGestaoOfertas;

    private ProvedorTokenJwt provedorTokenJwt;

    @BeforeEach
    void setup() {
        provedorTokenJwt = new ProvedorTokenJwt("ChaveSuperSeguraMandabaaParaAssinaturaDeTokenJwtComMaisDe256Bits2026!", 24);
    }

    @Test
    @DisplayName("Controle de Acesso - Deve gerar e validar token JWT com identificação do usuário e perfil USUARIO")
    void deveGerarEValidarTokenJwtComIdentificacaoEPerfilUsuario() {
        // GIVEN: um usuário cidadão/reciclador autenticado com perfil USUARIO
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email("alex@mandabaa.com")
                .cpf("12345678900")
                .perfil(Perfil.USUARIO)
                .build();

        // WHEN: o token JWT é gerado pelo provedor de segurança
        String token = provedorTokenJwt.gerarToken(usuario);

        // THEN: o token deve ser válido e conter os dados do usuário autenticado com perfil USUARIO
        assertNotNull(token);
        assertFalse(token.isBlank());
        assertTrue(provedorTokenJwt.validarToken(token));

        UsuarioAutenticado autenticado = provedorTokenJwt.extrairUsuario(token);
        assertNotNull(autenticado);
        assertEquals(1L, autenticado.getId());
        assertEquals("alex@mandabaa.com", autenticado.getEmail());
        assertEquals("Alex Silva", autenticado.getNome());
        assertEquals(Perfil.USUARIO, autenticado.getPerfil());
    }

    @Test
    @DisplayName("Controle de Acesso - Deve gerar e validar token JWT com perfil EMPRESA para gestão de benefícios")
    void deveGerarEValidarTokenJwtComPerfilEmpresa() {
        // GIVEN: uma conta de parceiro comercial autenticado com perfil EMPRESA
        Usuario empresa = Usuario.builder()
                .id(7L)
                .nome("Mercado Verde Ltda")
                .email("contato@verde.com")
                .perfil(Perfil.EMPRESA)
                .build();

        // WHEN: o token JWT é gerado para a empresa parceira
        String token = provedorTokenJwt.gerarToken(empresa);

        // THEN: o token deve identificar a empresa com autoridade e perfil EMPRESA
        assertTrue(provedorTokenJwt.validarToken(token));
        UsuarioAutenticado autenticado = provedorTokenJwt.extrairUsuario(token);
        assertNotNull(autenticado);
        assertEquals(7L, autenticado.getId());
        assertEquals("contato@verde.com", autenticado.getEmail());
        assertEquals(Perfil.EMPRESA, autenticado.getPerfil());
    }

    @Test
    @DisplayName("Controle de Acesso - Deve bloquear (403 Forbidden) quando USUARIO tentar acessar operação exclusiva de EMPRESA")
    void deveBloquearUsuarioAoTentarAcessarOperacaoExclusivaDeEmpresa() throws Exception {
        // GIVEN: um token JWT pertencente a um reciclador comum (perfil USUARIO)
        Usuario usuarioComum = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email("alex@mandabaa.com")
                .perfil(Perfil.USUARIO)
                .build();

        String tokenUsuario = provedorTokenJwt.gerarToken(usuarioComum);

        // WHEN: o usuário tenta acessar uma rota restrita de gestão de ofertas (/api/empresas/{id}/ofertas)
        // THEN: a requisição deve ser bloqueada com status HTTP 403 Forbidden e mensagem de acesso negado
        mockMvc.perform(get("/api/empresas/1/ofertas")
                        .header("Authorization", "Bearer " + tokenUsuario))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value("ERRO"))
                .andExpect(jsonPath("$.mensagem").value("Acesso negado. Seu perfil não tem permissão para acessar este recurso."));
    }
}
