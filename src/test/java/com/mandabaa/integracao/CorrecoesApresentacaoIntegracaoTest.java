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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes que REPRODUZEM os erros encontrados na avaliação antes da apresentação.
 * Escritos antes das correções (fase RED).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CorrecoesApresentacaoIntegracaoTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;
    @Autowired private RepositorioResgate repositorioResgate;
    @Autowired private RepositorioColeta repositorioColeta;
    @Autowired private RepositorioOrdemColetaLote repositorioOrdemColetaLote;
    @Autowired private RepositorioOferta repositorioOferta;
    @Autowired private RepositorioEmpresaParceira repositorioEmpresaParceira;
    @Autowired private RepositorioEmpresa repositorioEmpresa;
    @Autowired private RepositorioUsuario repositorioUsuario;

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

    // ---------------------------------------------------------------- apoio

    private record Conta(long id, String token) { }

    private JsonNode corpo(ResultActions resultado) throws Exception {
        return json.readTree(resultado.andReturn().getResponse().getContentAsString());
    }

    private ResultActions enviar(MockHttpServletRequestBuilder pedido, Conta conta, String conteudo) throws Exception {
        if (conta != null) {
            pedido.header("Authorization", "Bearer " + conta.token());
        }
        if (conteudo != null) {
            pedido.contentType(MediaType.APPLICATION_JSON).content(conteudo);
        }
        return mockMvc.perform(pedido);
    }

    private Conta cidadao(String email) throws Exception {
        JsonNode r = corpo(enviar(post("/api/auth/cadastro"), null,
                "{\"nome\":\"Pessoa\",\"email\":\"" + email + "\",\"senha\":\"123456\"}").andExpect(status().isCreated()));
        return new Conta(r.get("usuarioId").asLong(), r.get("token").asText());
    }

    private Conta empresa(String nome, String email, String cnpj) throws Exception {
        JsonNode r = corpo(enviar(post("/api/empresa/auth/cadastro"), null,
                "{\"nomeFantasia\":\"" + nome + "\",\"razaoSocial\":\"" + nome + " Ltda\",\"cnpj\":\"" + cnpj
                        + "\",\"email\":\"" + email + "\",\"senha\":\"123456\"}").andExpect(status().isCreated()));
        return new Conta(r.get("empresaId").asLong(), r.get("token").asText());
    }

    private String oferta(String tipo, String extra) {
        return "{\"titulo\":\"Oferta " + tipo + "\",\"descricao\":\"Descricao\",\"condicoes\":\"Regras\",\"tipo\":\"" + tipo
                + "\",\"custoPontos\":100,\"estoque\":5,\"validade\":\"" + LocalDate.now().plusDays(30) + "\"" + extra + "}";
    }

    private long criarOferta(Conta empresa, String tipo) throws Exception {
        String extra = tipo.equals("CASHBACK") ? ",\"valorCashback\":2.00" : "";
        return corpo(enviar(post("/api/empresa/ofertas"), empresa, oferta(tipo, extra))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private void entregar(Conta cidadao, double kg) throws Exception {
        enviar(post("/api/coletas"), cidadao, "{\"usuarioId\":" + cidadao.id() + ",\"pontoColeta\":\"P\",\"pesoKg\":" + kg + ",\"bonus\":0}")
                .andExpect(status().isCreated());
    }

    private JsonNode resgatar(Conta cidadao, long ofertaId, String tipo) throws Exception {
        return corpo(enviar(post("/api/resgates"), cidadao, "{\"usuarioId\":" + cidadao.id() + ",\"ofertaId\":" + ofertaId
                + ",\"tipo\":\"" + tipo + "\",\"chavePix\":\"a@b.com\"}").andExpect(status().isCreated()));
    }

    // ---------------------------------------------------------------- 1. validador de cupom

    @Test
    @DisplayName("Erro 1: o validador de cupons deve recusar código de cashback e mantê-lo pendente")
    void validadorNaoDeveAceitarCashback() throws Exception {
        Conta loja = empresa("Loja", "loja@x.com", "11111111000111");
        long ofertaId = criarOferta(loja, "CASHBACK");
        Conta alex = cidadao("alex@x.com");
        entregar(alex, 10);
        JsonNode resgate = resgatar(alex, ofertaId, "CASHBACK");

        enviar(post("/api/empresa/cupons/validar"), loja,
                "{\"codigoComprovante\":\"" + resgate.get("codigoComprovante").asText() + "\"}")
                .andExpect(jsonPath("$.valido").value(false));

        assertEquals("PAGAMENTO_PENDENTE",
                repositorioResgate.findById(resgate.get("resgateId").asLong()).orElseThrow().getSituacao());
    }

    // ---------------------------------------------------------------- 2. dados de outro usuário

    @Test
    @DisplayName("Erro 2: um usuário não pode ver nem usar os dados de outro")
    void usuarioNaoDeveAcessarDadosDeOutro() throws Exception {
        Conta alex = cidadao("alex@x.com");
        Conta maria = cidadao("maria@x.com");
        long ofertaId = criarOferta(empresa("Loja", "loja@x.com", "11111111000111"), "CUPOM");

        enviar(get("/api/carteira/" + maria.id()), alex, null).andExpect(status().isForbidden());
        enviar(get("/api/coletas/usuario/" + maria.id()), alex, null).andExpect(status().isForbidden());
        enviar(get("/api/resgates/usuario/" + maria.id()), alex, null).andExpect(status().isForbidden());
        enviar(post("/api/coletas"), alex, "{\"usuarioId\":" + maria.id() + ",\"pontoColeta\":\"P\",\"pesoKg\":1}")
                .andExpect(status().isForbidden());
        enviar(post("/api/resgates"), alex, "{\"usuarioId\":" + maria.id() + ",\"ofertaId\":" + ofertaId + ",\"tipo\":\"CUPOM\"}")
                .andExpect(status().isForbidden());
        enviar(get("/api/carteira/" + alex.id()), alex, null).andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- 3. limites da entrega

    @Test
    @DisplayName("Erro 3: entrega limitada a 100 kg e 500 pontos de bônus")
    void deveLimitarPesoEBonus() throws Exception {
        Conta alex = cidadao("alex@x.com");

        enviar(post("/api/coletas"), alex, "{\"usuarioId\":" + alex.id() + ",\"pontoColeta\":\"P\",\"pesoKg\":100.1}")
                .andExpect(status().isBadRequest());
        enviar(post("/api/coletas"), alex, "{\"usuarioId\":" + alex.id() + ",\"pontoColeta\":\"P\",\"pesoKg\":1,\"bonus\":501}")
                .andExpect(status().isBadRequest());
        enviar(post("/api/coletas"), alex, "{\"usuarioId\":" + alex.id() + ",\"pontoColeta\":\"P\",\"pesoKg\":100,\"bonus\":500}")
                .andExpect(status().isCreated());
    }

    // ---------------------------------------------------------------- 4 e 5. isolamento entre empresas

    @Test
    @DisplayName("Erros 4 e 5: empresa com o mesmo nome não vê ofertas, cashbacks nem opera resgates de outra")
    void empresaNaoDeveAcessarDadosDeOutra() throws Exception {
        Conta dona = empresa("Mercado", "dona@x.com", "11111111000111");
        Conta intrusa = empresa("Mercado", "intrusa@x.com", "22222222000122");
        long cupomId = criarOferta(dona, "CUPOM");
        long cashbackId = criarOferta(dona, "CASHBACK");
        Conta alex = cidadao("alex@x.com");
        entregar(alex, 10);
        JsonNode cupom = resgatar(alex, cupomId, "CUPOM");
        JsonNode cashback = resgatar(alex, cashbackId, "CASHBACK");

        enviar(get("/api/empresa/ofertas"), intrusa, null).andExpect(jsonPath("$", hasSize(0)));
        enviar(get("/api/resgates/cashback/pendentes"), intrusa, null).andExpect(jsonPath("$", hasSize(0)));
        enviar(patch("/api/resgates/" + cashback.get("resgateId").asLong() + "/confirmar-pagamento"), intrusa, null)
                .andExpect(status().isForbidden());
        enviar(post("/api/empresa/cupons/validar"), intrusa,
                "{\"codigoComprovante\":\"" + cupom.get("codigoComprovante").asText() + "\"}")
                .andExpect(jsonPath("$.valido").value(false));

        enviar(get("/api/empresa/ofertas"), dona, null).andExpect(jsonPath("$", hasSize(2)));
        enviar(get("/api/resgates/cashback/pendentes"), dona, null).andExpect(jsonPath("$", hasSize(1)));
    }

    // ---------------------------------------------------------------- US04: o que faltava

    @Test
    @DisplayName("US04: exige descrição, validade e valor ou percentual do cashback; promoção exige início")
    void deveValidarCamposDaOferta() throws Exception {
        Conta loja = empresa("Loja", "loja@x.com", "11111111000111");

        enviar(post("/api/empresa/ofertas"), loja, oferta("CUPOM", "").replace("\"descricao\":\"Descricao\",", ""))
                .andExpect(status().isBadRequest());
        enviar(post("/api/empresa/ofertas"), loja,
                "{\"titulo\":\"T\",\"descricao\":\"D\",\"tipo\":\"CUPOM\",\"custoPontos\":100,\"estoque\":1}")
                .andExpect(status().isBadRequest());
        enviar(post("/api/empresa/ofertas"), loja, oferta("CASHBACK", "")).andExpect(status().isBadRequest());
        enviar(post("/api/empresa/ofertas"), loja, oferta("CUPOM", ",\"promocional\":true")).andExpect(status().isBadRequest());
        enviar(post("/api/empresa/ofertas"), loja, oferta("CASHBACK", ",\"percentualCashback\":10"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.percentualCashback").value(10));
    }

    @Test
    @DisplayName("US04: o painel informa quantos benefícios foram resgatados e utilizados")
    void deveInformarResgatadosEUtilizados() throws Exception {
        Conta loja = empresa("Loja", "loja@x.com", "11111111000111");
        long cupomId = criarOferta(loja, "CUPOM");
        Conta alex = cidadao("alex@x.com");
        entregar(alex, 10);
        JsonNode primeiro = resgatar(alex, cupomId, "CUPOM");
        resgatar(alex, cupomId, "CUPOM");
        enviar(post("/api/empresa/cupons/validar"), loja,
                "{\"codigoComprovante\":\"" + primeiro.get("codigoComprovante").asText() + "\"}")
                .andExpect(jsonPath("$.valido").value(true));

        enviar(get("/api/empresa/ofertas"), loja, null)
                .andExpect(jsonPath("$[0].quantidadeResgatada").value(2))
                .andExpect(jsonPath("$[0].quantidadeUtilizada").value(1));
    }

    @Test
    @DisplayName("US04: oferta promocional que ainda não começou não pode ser resgatada")
    void naoDeveResgatarPromocaoAntesDoInicio() throws Exception {
        Conta loja = empresa("Loja", "loja@x.com", "11111111000111");
        long ofertaId = corpo(enviar(post("/api/empresa/ofertas"), loja,
                oferta("CUPOM", ",\"promocional\":true,\"inicioValidade\":\"" + LocalDate.now().plusDays(3) + "\""))
                .andExpect(status().isCreated())).get("id").asLong();
        Conta alex = cidadao("alex@x.com");
        entregar(alex, 10);

        enviar(post("/api/resgates"), alex, "{\"usuarioId\":" + alex.id() + ",\"ofertaId\":" + ofertaId + ",\"tipo\":\"CUPOM\"}")
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- rota antiga

    @Test
    @DisplayName("Rota antiga /api/empresas/{id}/ofertas não aceita mais escrita")
    void rotaAntigaNaoDeveAceitarEscrita() throws Exception {
        Conta loja = empresa("Loja", "loja@x.com", "11111111000111");

        enviar(post("/api/empresas/1/ofertas"), loja, oferta("CUPOM", "")).andExpect(status().isForbidden());
    }
}
