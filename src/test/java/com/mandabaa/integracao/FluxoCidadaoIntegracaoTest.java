package com.mandabaa.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mandabaa.carteira.entidade.Resgate;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.coletas.repositorio.RepositorioColeta;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.parceiros.repositorio.RepositorioEmpresaParceira;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.usuarios.entidade.Usuario;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração ponta a ponta (Pessoa 5 — Sprint 6):
 * Verifica os fluxos principais do cidadão sem mocks (API → Segurança JWT → Serviço → JPA → Banco):
 * cadastro, login, coleta (US01), carteira (US05) e resgate de cupom/cashback (US03).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoCidadaoIntegracaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RepositorioUsuario repositorioUsuario;

    @Autowired
    private RepositorioColeta repositorioColeta;

    @Autowired
    private RepositorioOferta repositorioOferta;

    @Autowired
    private RepositorioResgate repositorioResgate;

    @Autowired
    private RepositorioEmpresaParceira repositorioEmpresaParceira;

    @BeforeEach
    void limparBanco() {
        repositorioResgate.deleteAll();
        repositorioColeta.deleteAll();
        repositorioOferta.deleteAll();
        repositorioEmpresaParceira.deleteAll();
        repositorioUsuario.deleteAll();
    }

    @Test
    @DisplayName("Integração - Fluxo completo: cadastro, login JWT, carteira, coleta com bônus e resgate de cupom e cashback")
    void deveExecutarFluxoCompletoDoCidadaoComPersistenciaReal() throws Exception {
        // 1. Cadastro do cidadão via API
        MvcResult cadastroResult = mockMvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Alex Integracao\",\"email\":\"alex.int@mandabaa.com\",\"cpf\":\"11122233344\",\"senha\":\"123456\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.perfil").value("USUARIO"))
                .andReturn();

        JsonNode cadastroJson = objectMapper.readTree(cadastroResult.getResponse().getContentAsString());
        long usuarioId = cadastroJson.get("usuarioId").asLong();

        // Confirma no banco que a senha foi salva com hash BCrypt (nunca texto plano)
        Usuario usuarioSalvo = repositorioUsuario.findById(usuarioId).orElseThrow();
        assertNotEquals("123456", usuarioSalvo.getSenha());
        assertTrue(usuarioSalvo.getSenha().startsWith("$2"));

        // 2. Login por e-mail devolve JWT válido
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"alex.int@mandabaa.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.usuarioId").value(usuarioId))
                .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("token").asText();

        // 3. Carteira inicial zerada (US05)
        mockMvc.perform(get("/api/carteira/" + usuarioId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPontos").value(0))
                .andExpect(jsonPath("$.semSaldo").value(true));

        // 4. Registrar coleta de 20 kg com bônus 50 -> 1000 + 50 = 1050 pontos (US01)
        mockMvc.perform(post("/api/coletas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + usuarioId + ",\"pontoColeta\":\"Cooperativa Verde\",\"pesoKg\":20.0,\"bonus\":50}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pontosRecebidos").value(1000))
                .andExpect(jsonPath("$.bonusRecebido").value(50));

        // 5. Conferir histórico e carteira atualizados no banco
        mockMvc.perform(get("/api/coletas/usuario/" + usuarioId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPetKg").value(20.0))
                .andExpect(jsonPath("$.totalPontosRecebidos").value(1000))
                .andExpect(jsonPath("$.totalBonusRecebidos").value(50))
                .andExpect(jsonPath("$.coletas", hasSize(1)));

        mockMvc.perform(get("/api/carteira/" + usuarioId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoPontos").value(1050))
                .andExpect(jsonPath("$.equivalenteReais").value(21.0))
                .andExpect(jsonPath("$.semSaldo").value(false));

        // 6. Cadastrar ofertas reais no banco (cupom e cashback) e listar pelo endpoint público
        Oferta cupom = repositorioOferta.save(Oferta.builder()
                .parceiro("Supermercado Verde")
                .titulo("Desconto de 10%")
                .descricao("Desconto em compras sustentáveis")
                .condicoes("Compras acima de R$ 50")
                .tipo("CUPOM")
                .custoPontos(500)
                .estoque(5)
                .validade(LocalDate.now().plusDays(30))
                .ativa(true)
                .build());

        Oferta cashback = repositorioOferta.save(Oferta.builder()
                .parceiro("Mandabaa Cashback")
                .titulo("Cashback de R$ 5,00")
                .descricao("Receba R$ 5 via PIX")
                .condicoes("Crédito em até 2 dias úteis")
                .tipo("CASHBACK")
                .valorCashback(new BigDecimal("5.00"))
                .custoPontos(250)
                .estoque(10)
                .validade(LocalDate.now().plusDays(30))
                .ativa(true)
                .build());

        mockMvc.perform(get("/api/ofertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // 7. Resgatar cupom (1050 - 500 = 550 pontos; estoque 5 -> 4)
        mockMvc.perform(post("/api/resgates")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + usuarioId + ",\"ofertaId\":" + cupom.getId() + ",\"tipo\":\"CUPOM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("DISPONIVEL"))
                .andExpect(jsonPath("$.novoSaldo").value(550))
                .andExpect(jsonPath("$.codigoComprovante", notNullValue()));

        // 8. Resgatar cashback (550 - 250 = 300 pontos; estoque 10 -> 9)
        mockMvc.perform(post("/api/resgates")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + usuarioId + ",\"ofertaId\":" + cashback.getId() + ",\"tipo\":\"CASHBACK\",\"chavePix\":\"alex@pix.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("PAGAMENTO_PENDENTE"))
                .andExpect(jsonPath("$.novoSaldo").value(300));

        // 9. Confirmar persistência real no banco (usuário, estoques e histórico de resgates)
        assertEquals(300, repositorioUsuario.findById(usuarioId).orElseThrow().getSaldoPontos());
        assertEquals(4, repositorioOferta.findById(cupom.getId()).orElseThrow().getEstoque());
        assertEquals(9, repositorioOferta.findById(cashback.getId()).orElseThrow().getEstoque());

        List<Resgate> resgatesNoBanco = repositorioResgate.findByUsuarioIdOrderByCriadoEmDesc(usuarioId);
        assertEquals(2, resgatesNoBanco.size());

        mockMvc.perform(get("/api/resgates/usuario/" + usuarioId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("Integração - Dois cadastros consecutivos sem CPF não devem colidir na restrição UNIQUE do banco")
    void devePermitirVariosCadastrosSemCpf() throws Exception {
        MvcResult r1 = mockMvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sem Cpf 1\",\"email\":\"semcpf1@mandabaa.com\",\"cpf\":\"\",\"senha\":\"123456\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult r2 = mockMvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sem Cpf 2\",\"email\":\"semcpf2@mandabaa.com\",\"cpf\":\"   \",\"senha\":\"123456\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        long id1 = objectMapper.readTree(r1.getResponse().getContentAsString()).get("usuarioId").asLong();
        long id2 = objectMapper.readTree(r2.getResponse().getContentAsString()).get("usuarioId").asLong();

        assertNull(repositorioUsuario.findById(id1).orElseThrow().getCpf());
        assertNull(repositorioUsuario.findById(id2).orElseThrow().getCpf());
    }

    @Test
    @DisplayName("Integração - Saldo insuficiente e oferta esgotada não devem alterar saldo nem estoque no banco")
    void deveManterIntegridadeDoBancoQuandoResgateFalhar() throws Exception {
        MvcResult cadastro = mockMvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Maria Teste\",\"email\":\"maria.int@mandabaa.com\",\"cpf\":\"55566677788\",\"senha\":\"123456\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(cadastro.getResponse().getContentAsString());
        long usuarioId = json.get("usuarioId").asLong();
        String token = json.get("token").asText();

        // Credita 200 pontos via coleta (4 kg x 50 pts)
        mockMvc.perform(post("/api/coletas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + usuarioId + ",\"pontoColeta\":\"Ecoponto Central\",\"pesoKg\":4.0,\"bonus\":0}"))
                .andExpect(status().isCreated());

        Oferta ofertaCara = repositorioOferta.save(Oferta.builder()
                .parceiro("Mercado Verde")
                .titulo("Cupom 500 pts")
                .tipo("CUPOM")
                .custoPontos(500)
                .estoque(8)
                .validade(LocalDate.now().plusDays(15))
                .ativa(true)
                .build());

        Oferta ofertaEsgotada = repositorioOferta.save(Oferta.builder()
                .parceiro("EcoLuz")
                .titulo("Desconto Esgotado")
                .tipo("CUPOM")
                .custoPontos(100)
                .estoque(0)
                .validade(LocalDate.now().plusDays(15))
                .ativa(true)
                .build());

        // Saldo insuficiente (200 < 500 -> faltam 300 pontos)
        mockMvc.perform(post("/api/resgates")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + usuarioId + ",\"ofertaId\":" + ofertaCara.getId() + ",\"tipo\":\"CUPOM\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"))
                .andExpect(jsonPath("$.mensagem", containsString("300")));

        // Oferta esgotada
        mockMvc.perform(post("/api/resgates")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + usuarioId + ",\"ofertaId\":" + ofertaEsgotada.getId() + ",\"tipo\":\"CUPOM\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));

        // Confirma integridade no banco: saldo continua 200, estoque continua 8 e nenhum resgate salvo
        assertEquals(200, repositorioUsuario.findById(usuarioId).orElseThrow().getSaldoPontos());
        assertEquals(8, repositorioOferta.findById(ofertaCara.getId()).orElseThrow().getEstoque());
        assertEquals(0, repositorioResgate.findByUsuarioIdOrderByCriadoEmDesc(usuarioId).size());
    }
}
