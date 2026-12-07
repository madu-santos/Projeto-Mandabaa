package com.mandabaa.integracao;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.coletas.repositorio.RepositorioColeta;
import com.mandabaa.empresa.repositorio.RepositorioEmpresa;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração de segurança, acesso indevido, dados inválidos e mensagens de erro
 * com a cadeia real do Spring Security + Filtro JWT + ManipuladorGlobalDeExcecoes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaEValidacoesIntegracaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RepositorioResgate repositorioResgate;

    @Autowired
    private RepositorioColeta repositorioColeta;

    @Autowired
    private RepositorioOferta repositorioOferta;

    @Autowired
    private RepositorioEmpresa repositorioEmpresa;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @BeforeEach
    void limparBanco() {
        repositorioResgate.deleteAll();
        repositorioColeta.deleteAll();
        repositorioOferta.deleteAll();
        repositorioEmpresa.deleteAll();
        repositorioUsuario.deleteAll();
    }

    @Test
    @DisplayName("Integração Segurança - Rotas protegidas sem token ou com token adulterado devem retornar 401")
    void deveBloquearAcessoSemTokenOuComTokenInvalido() throws Exception {
        mockMvc.perform(get("/api/carteira/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("ERRO"));

        mockMvc.perform(get("/api/coletas/usuario/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("ERRO"));

        mockMvc.perform(get("/api/empresa/relatorio-esg"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("ERRO"));

        mockMvc.perform(get("/api/carteira/1")
                        .header("Authorization", "Bearer token.invalido.adulterado"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("ERRO"));
    }

    @Test
    @DisplayName("Integração Segurança - Usuário comum (ROLE_USUARIO) não pode acessar rotas exclusivas de EMPRESA (403)")
    void deveBloquearUsuarioComumEmRotasDeEmpresa() throws Exception {
        MvcResult cadastro = mockMvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Cidadao Comum\",\"email\":\"comum@mandabaa.com\",\"cpf\":\"99988877766\",\"senha\":\"123456\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String tokenCidadao = objectMapper.readTree(cadastro.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/empresa/relatorio-esg")
                        .header("Authorization", "Bearer " + tokenCidadao))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value("ERRO"));

        mockMvc.perform(get("/api/empresas/1/ofertas")
                        .header("Authorization", "Bearer " + tokenCidadao))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value("ERRO"));

        mockMvc.perform(get("/api/resgates/cashback/pendentes")
                        .header("Authorization", "Bearer " + tokenCidadao))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value("ERRO"));

        mockMvc.perform(patch("/api/resgates/1/confirmar-pagamento")
                        .header("Authorization", "Bearer " + tokenCidadao))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value("ERRO"));
    }

    @Test
    @DisplayName("Integração Validações - Dados inválidos, senha errada e e-mail duplicado devem retornar erro JSON 400 sem HTTP 500")
    void deveRetornarMensagensDeErroClarasParaEntradasInvalidas() throws Exception {
        MvcResult cadastro = mockMvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Usuario Valido\",\"email\":\"valido@mandabaa.com\",\"cpf\":\"12312312312\",\"senha\":\"123456\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(cadastro.getResponse().getContentAsString()).get("token").asText();
        long meuId = objectMapper.readTree(cadastro.getResponse().getContentAsString()).get("usuarioId").asLong();

        // Cadastro com e-mail duplicado -> 400
        mockMvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Outro\",\"email\":\"valido@mandabaa.com\",\"cpf\":\"\",\"senha\":\"123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));

        // Login com senha incorreta -> 400
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"valido@mandabaa.com\",\"senha\":\"senhaErrada\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));

        // Coleta com peso negativo -> 400
        mockMvc.perform(post("/api/coletas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + meuId + ",\"pontoColeta\":\"Centro\",\"pesoKg\":-5.0,\"bonus\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));

        // JSON malformado (texto em campo numérico) -> 400
        mockMvc.perform(post("/api/coletas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + meuId + ",\"pontoColeta\":\"Centro\",\"pesoKg\":\"invalido\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));

        // ID não numérico na rota -> 400
        mockMvc.perform(get("/api/carteira/abc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));
    }
}
