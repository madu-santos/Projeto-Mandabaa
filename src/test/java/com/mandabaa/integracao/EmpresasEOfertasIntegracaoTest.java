package com.mandabaa.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.coletas.repositorio.RepositorioColeta;
import com.mandabaa.empresa.repositorio.RepositorioEmpresa;
import com.mandabaa.empresa.repositorio.RepositorioOrdemColetaLote;
import com.mandabaa.parceiros.repositorio.RepositorioEmpresaParceira;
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

import java.time.LocalDate;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração das novas funcionalidades empresariais da Sprint 6 (US04 e Portal B2B):
 * cadastro/login de empresa com JWT ROLE_EMPRESA, gestão de ofertas, validação de cupom,
 * confirmação de pagamento de cashback, relatório ESG e lotes de matéria-prima.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmpresasEOfertasIntegracaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RepositorioResgate repositorioResgate;

    @Autowired
    private RepositorioColeta repositorioColeta;

    @Autowired
    private RepositorioOrdemColetaLote repositorioOrdemColetaLote;

    @Autowired
    private RepositorioOferta repositorioOferta;

    @Autowired
    private RepositorioEmpresaParceira repositorioEmpresaParceira;

    @Autowired
    private RepositorioEmpresa repositorioEmpresa;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @BeforeEach
    void limparBanco() {
        repositorioResgate.deleteAll();
        repositorioColeta.deleteAll();
        repositorioOrdemColetaLote.deleteAll();
        repositorioOferta.deleteAll();
        repositorioEmpresaParceira.deleteAll();
        repositorioEmpresa.deleteAll();
        repositorioUsuario.deleteAll();
    }

    @Test
    @DisplayName("Integração B2B + US03 - Empresa cria ofertas, cidadão resgata, empresa valida cupom e confirma cashback")
    void deveIntegrarPortalEmpresaComResgateDeCupomECashback() throws Exception {
        // 1. Cadastrar empresa no Portal B2B (rota pública) e obter JWT ROLE_EMPRESA
        MvcResult cadastroEmpresa = mockMvc.perform(post("/api/empresa/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeFantasia\":\"Mercado Verde B2B\",\"razaoSocial\":\"Mercado Verde Ltda\",\"cnpj\":\"11222333000188\",\"email\":\"b2b@verde.com\",\"senha\":\"123456\",\"ramoAtuacao\":\"Supermercado\",\"descricao\":\"Parceiro sustentável\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andReturn();

        String tokenEmpresa = objectMapper.readTree(cadastroEmpresa.getResponse().getContentAsString()).get("token").asText();

        // Listagem pública de empresas deve incluir a nova empresa
        mockMvc.perform(get("/api/empresas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nomeFantasia").value("Mercado Verde B2B"));

        // 2. Empresa cadastra oferta de cupom e oferta de cashback
        String validadeFutura = LocalDate.now().plusDays(45).toString();
        MvcResult ofertaCupomRes = mockMvc.perform(post("/api/empresa/ofertas")
                        .header("Authorization", "Bearer " + tokenEmpresa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parceiro\":\"Mercado Verde B2B\",\"titulo\":\"Cupom 15%\",\"descricao\":\"Desconto geral\",\"condicoes\":\"Uso único\",\"tipo\":\"CUPOM\",\"custoPontos\":200,\"estoque\":5,\"validade\":\"" + validadeFutura + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long ofertaCupomId = objectMapper.readTree(ofertaCupomRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult ofertaCashbackRes = mockMvc.perform(post("/api/empresa/ofertas")
                        .header("Authorization", "Bearer " + tokenEmpresa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parceiro\":\"Mercado Verde B2B\",\"titulo\":\"Cashback R$ 5\",\"descricao\":\"PIX\",\"condicoes\":\"Até 2 dias úteis\",\"tipo\":\"CASHBACK\",\"valorCashback\":5.00,\"custoPontos\":250,\"estoque\":5,\"validade\":\"" + validadeFutura + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long ofertaCashbackId = objectMapper.readTree(ofertaCashbackRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Cidadão se cadastra, faz coleta (10 kg = 500 pontos) e resgata cupom e cashback
        MvcResult cadastroCidadao = mockMvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Joao Recicla\",\"email\":\"joao@mandabaa.com\",\"cpf\":\"22233344455\",\"senha\":\"123456\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode cidadaoJson = objectMapper.readTree(cadastroCidadao.getResponse().getContentAsString());
        long cidadaoId = cidadaoJson.get("usuarioId").asLong();
        String tokenCidadao = cidadaoJson.get("token").asText();

        mockMvc.perform(post("/api/coletas")
                        .header("Authorization", "Bearer " + tokenCidadao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + cidadaoId + ",\"pontoColeta\":\"Cooperativa Verde\",\"pesoKg\":10.0,\"bonus\":0}"))
                .andExpect(status().isCreated());

        MvcResult resgateCupomRes = mockMvc.perform(post("/api/resgates")
                        .header("Authorization", "Bearer " + tokenCidadao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + cidadaoId + ",\"ofertaId\":" + ofertaCupomId + ",\"tipo\":\"CUPOM\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode resgateCupomJson = objectMapper.readTree(resgateCupomRes.getResponse().getContentAsString());
        long resgateCupomId = resgateCupomJson.get("resgateId").asLong();
        String codigoCupom = resgateCupomJson.get("codigoComprovante").asText();

        MvcResult resgateCashbackRes = mockMvc.perform(post("/api/resgates")
                        .header("Authorization", "Bearer " + tokenCidadao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + cidadaoId + ",\"ofertaId\":" + ofertaCashbackId + ",\"tipo\":\"CASHBACK\",\"chavePix\":\"joao@pix.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("PAGAMENTO_PENDENTE"))
                .andReturn();
        long resgateCashbackId = objectMapper.readTree(resgateCashbackRes.getResponse().getContentAsString()).get("resgateId").asLong();

        // 4. Empresa valida cupom no caixa -> transição DISPONIVEL -> UTILIZADO
        mockMvc.perform(post("/api/empresa/cupons/validar")
                        .header("Authorization", "Bearer " + tokenEmpresa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoComprovante\":\"" + codigoCupom + "\",\"empresaNome\":\"Mercado Verde B2B\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true));

        assertEquals("UTILIZADO", repositorioResgate.findById(resgateCupomId).orElseThrow().getSituacao());

        // 5. Empresa lista cashbacks pendentes e confirma pagamento -> PAGAMENTO_CONFIRMADO
        mockMvc.perform(get("/api/resgates/cashback/pendentes")
                        .header("Authorization", "Bearer " + tokenEmpresa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].resgateId").value(resgateCashbackId));

        mockMvc.perform(patch("/api/resgates/" + resgateCashbackId + "/confirmar-pagamento")
                        .header("Authorization", "Bearer " + tokenEmpresa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("PAGAMENTO_CONFIRMADO"));

        assertEquals("PAGAMENTO_CONFIRMADO", repositorioResgate.findById(resgateCashbackId).orElseThrow().getSituacao());

        // 6. Empresa solicita lote de coleta e gera relatório ESG
        mockMvc.perform(post("/api/empresa/lotes")
                        .header("Authorization", "Bearer " + tokenEmpresa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empresaNome\":\"Mercado Verde B2B\",\"pontoColeta\":\"Cooperativa Verde\",\"pesoKg\":50.0,\"dataPrevista\":\"" + LocalDate.now().plusDays(5) + "\",\"transportadora\":\"EcoTrans\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/empresa/lotes")
                        .header("Authorization", "Bearer " + tokenEmpresa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/empresa/relatorio-esg")
                        .header("Authorization", "Bearer " + tokenEmpresa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeFantasia").value("Mercado Verde B2B"))
                .andExpect(jsonPath("$.codigoAutenticidadeCertificado", notNullValue()))
                .andExpect(jsonPath("$.totalCuponsValidados", greaterThanOrEqualTo(1)));
    }

    @Test
    @DisplayName("Integração US04 - Gestão de ofertas em /api/empresas/{id}/ofertas deve cadastrar, listar e desativar no banco")
    void deveGerenciarOfertasViaRotasDeParceiros() throws Exception {
        // Cadastra empresa parceira (POST /api/empresas é público)
        MvcResult empresaRes = mockMvc.perform(post("/api/empresas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Farmácia Vida\",\"email\":\"vida@farmacia.com\",\"cnpj\":\"33444555000199\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long empresaParceiraId = objectMapper.readTree(empresaRes.getResponse().getContentAsString()).get("id").asLong();

        // Obtém token ROLE_EMPRESA via cadastro no portal de empresas
        MvcResult authEmpresa = mockMvc.perform(post("/api/empresa/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeFantasia\":\"Farmácia Vida\",\"razaoSocial\":\"Farmácia Vida Ltda\",\"cnpj\":\"33444555000199\",\"email\":\"auth@farmacia.com\",\"senha\":\"123456\",\"ramoAtuacao\":\"Saúde\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String tokenEmpresa = objectMapper.readTree(authEmpresa.getResponse().getContentAsString()).get("token").asText();

        String validade = LocalDate.now().plusDays(20).toString();
        MvcResult ofertaRes = mockMvc.perform(post("/api/empresas/" + empresaParceiraId + "/ofertas")
                        .header("Authorization", "Bearer " + tokenEmpresa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Desconto 20%\",\"descricao\":\"Itens de higiene\",\"tipo\":\"DESCONTO\",\"custoPontos\":300,\"estoque\":10,\"validade\":\"" + validade + "\",\"condicoes\":\"Apresentar cupom no caixa\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativa").value(true))
                .andReturn();
        long ofertaId = objectMapper.readTree(ofertaRes.getResponse().getContentAsString()).get("id").asLong();

        // Listar ofertas da empresa
        mockMvc.perform(get("/api/empresas/" + empresaParceiraId + "/ofertas")
                        .header("Authorization", "Bearer " + tokenEmpresa))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Desativar oferta e confirmar no banco
        mockMvc.perform(patch("/api/empresas/" + empresaParceiraId + "/ofertas/" + ofertaId + "/ativacao")
                        .header("Authorization", "Bearer " + tokenEmpresa)
                        .param("ativa", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa").value(false));

        assertEquals(false, repositorioOferta.findById(ofertaId).orElseThrow().getAtiva());
    }
}
