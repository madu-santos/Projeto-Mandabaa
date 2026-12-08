package com.mandabaa.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.coletas.repositorio.RepositorioColeta;
import com.mandabaa.empresa.repositorio.RepositorioEmpresa;
import com.mandabaa.empresa.repositorio.RepositorioOrdemColetaLote;
import com.mandabaa.parceiros.repositorio.RepositorioEmpresaParceira;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.seguranca.ProvedorTokenJwt;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Reproduz os problemas encontrados na revisão do portal da empresa. Escritos antes das correções (fase RED). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RevisaoPortalEmpresaIntegracaoTest {

    private static final int PEDIDOS_SIMULTANEOS = 8;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;
    @Autowired private ProvedorTokenJwt provedorTokenJwt;
    @Autowired private RepositorioResgate repositorioResgate;
    @Autowired private RepositorioColeta repositorioColeta;
    @Autowired private RepositorioOrdemColetaLote repositorioOrdemColetaLote;
    @Autowired private RepositorioOferta repositorioOferta;
    @Autowired private RepositorioEmpresaParceira repositorioEmpresaParceira;
    @Autowired private RepositorioEmpresa repositorioEmpresa;
    @Autowired private RepositorioUsuario repositorioUsuario;

    @BeforeEach
    @AfterEach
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

    private record Resposta(int status, JsonNode corpo) { }

    private Resposta enviar(MockHttpServletRequestBuilder pedido, Conta conta, String conteudo) throws Exception {
        if (conta != null) {
            pedido.header("Authorization", "Bearer " + conta.token());
        }
        if (conteudo != null) {
            pedido.contentType(MediaType.APPLICATION_JSON).content(conteudo);
        }
        var resposta = mockMvc.perform(pedido).andReturn().getResponse();
        String texto = resposta.getContentAsString();
        return new Resposta(resposta.getStatus(), json.readTree(texto.isEmpty() ? "null" : texto));
    }

    private Conta cidadao(String email, double kg) throws Exception {
        JsonNode r = enviar(post("/api/auth/cadastro"), null,
                "{\"nome\":\"Pessoa\",\"email\":\"" + email + "\",\"senha\":\"123456\"}").corpo();
        Conta conta = new Conta(r.get("usuarioId").asLong(), r.get("token").asText());
        enviar(post("/api/coletas"), conta,
                "{\"usuarioId\":" + conta.id() + ",\"pontoColeta\":\"P\",\"pesoKg\":" + kg + ",\"bonus\":0}");
        return conta;
    }

    private Resposta cadastrarEmpresa(String nome, String email, String cnpj) throws Exception {
        return enviar(post("/api/empresa/auth/cadastro"), null, "{\"nomeFantasia\":\"" + nome + "\",\"cnpj\":\""
                + cnpj + "\",\"email\":\"" + email + "\",\"senha\":\"123456\"}");
    }

    private Conta empresa() throws Exception {
        JsonNode r = cadastrarEmpresa("Loja", "loja@x.com", "11111111000111").corpo();
        return new Conta(r.get("empresaId").asLong(), r.get("token").asText());
    }

    private Resposta publicar(Conta empresa, String tipo, int estoque, String extra) throws Exception {
        return enviar(post("/api/empresa/ofertas"), empresa, "{\"titulo\":\"T\",\"descricao\":\"D\",\"tipo\":\""
                + tipo + "\",\"custoPontos\":100,\"estoque\":" + estoque + ",\"validade\":\""
                + LocalDate.now().plusDays(30) + "\"" + extra + "}");
    }

    private Resposta resgatar(Conta cidadao, long ofertaId) throws Exception {
        return enviar(post("/api/resgates"), cidadao, "{\"usuarioId\":" + cidadao.id() + ",\"ofertaId\":" + ofertaId
                + ",\"tipo\":\"CUPOM\"}");
    }

    private Resposta validar(Conta empresa, String codigo) throws Exception {
        return enviar(post("/api/empresa/cupons/validar"), empresa, "{\"codigoComprovante\":\"" + codigo + "\"}");
    }

    private double petDoRelatorio(Conta empresa) throws Exception {
        return enviar(get("/api/empresa/relatorio-esg"), empresa, null).corpo().get("totalPetRecolhidoKg").asDouble();
    }

    private Resposta pedirLote(Conta empresa, double peso, LocalDate data, String transportadora) throws Exception {
        return enviar(post("/api/empresa/lotes"), empresa, "{\"pontoColeta\":\"Cooperativa Verde\",\"pesoKg\":" + peso
                + ",\"dataPrevista\":\"" + data + "\",\"transportadora\":\"" + transportadora + "\"}");
    }

    private List<Resposta> aoMesmoTempo(Callable<Resposta> pedido) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(PEDIDOS_SIMULTANEOS);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Resposta>> futuros = new ArrayList<>();
        for (int i = 0; i < PEDIDOS_SIMULTANEOS; i++) {
            futuros.add(executor.submit(() -> {
                largada.await();
                return pedido.call();
            }));
        }
        largada.countDown();
        List<Resposta> respostas = new ArrayList<>();
        for (Future<Resposta> futuro : futuros) {
            respostas.add(futuro.get());
        }
        executor.shutdown();
        return respostas;
    }

    // ---------------------------------------------------------------- concorrência

    @Test
    @DisplayName("Resgates simultâneos não vendem além do estoque")
    void resgatesSimultaneosRespeitamEstoque() throws Exception {
        Conta loja = empresa();
        long ofertaId = publicar(loja, "CUPOM", 1, "").corpo().get("id").asLong();
        Conta alex = cidadao("alex@x.com", 20);

        List<Resposta> respostas = aoMesmoTempo(() -> resgatar(alex, ofertaId));

        assertEquals(1, respostas.stream().filter(r -> r.status() == 201).count());
        assertEquals(1, repositorioResgate.count());
        assertEquals(900, repositorioUsuario.findById(alex.id()).orElseThrow().getSaldoPontos());
    }

    @Test
    @DisplayName("O mesmo cupom enviado ao mesmo tempo é aceito uma única vez")
    void cupomSimultaneoValeUmaVez() throws Exception {
        Conta loja = empresa();
        long ofertaId = publicar(loja, "CUPOM", 5, "").corpo().get("id").asLong();
        String codigo = resgatar(cidadao("alex@x.com", 20), ofertaId).corpo().get("codigoComprovante").asText();

        List<Resposta> respostas = aoMesmoTempo(() -> validar(loja, codigo));

        assertEquals(1, respostas.stream().filter(r -> r.corpo().path("valido").asBoolean()).count());
    }

    // ---------------------------------------------------------------- segurança

    @Test
    @DisplayName("Token assinado com a chave que estava no código-fonte não é aceito")
    void chavePublicaNaoAssinaTokens() throws Exception {
        ProvedorTokenJwt antigo = new ProvedorTokenJwt(
                "ChaveSuperSeguraMandabaaParaAssinaturaDeTokenJwtComMaisDe256Bits2026!", 1);
        String forjado = antigo.gerarToken(Usuario.builder().id(1L).email("x").nome("x").perfil(Perfil.EMPRESA).build());

        assertFalse(provedorTokenJwt.validarToken(forjado));
    }

    // ---------------------------------------------------------------- ESG e lotes

    @Test
    @DisplayName("ESG conta o cupom só depois de utilizado")
    void esgIgnoraCupomNaoUtilizado() throws Exception {
        Conta loja = empresa();
        long ofertaId = publicar(loja, "CUPOM", 5, "").corpo().get("id").asLong();
        String codigo = resgatar(cidadao("alex@x.com", 20), ofertaId).corpo().get("codigoComprovante").asText();

        assertEquals(0.0, petDoRelatorio(loja));
        validar(loja, codigo);
        assertEquals(2.0, petDoRelatorio(loja));
    }

    @Test
    @DisplayName("Lote só entra no ESG depois de confirmada a retirada")
    void loteContaSomenteDepoisDaRetirada() throws Exception {
        Conta loja = empresa();
        long loteId = pedirLote(loja, 50, LocalDate.now(), "T").corpo().get("id").asLong();

        assertEquals(0.0, petDoRelatorio(loja));
        assertEquals(200, enviar(patch("/api/empresa/lotes/" + loteId + "/retirada"), loja, null).status());
        assertEquals(50.0, petDoRelatorio(loja));
    }

    @Test
    @DisplayName("Lote recusa peso absurdo, data passada e transportadora vazia")
    void loteInvalidoERecusado() throws Exception {
        Conta loja = empresa();

        assertEquals(400, pedirLote(loja, 1_000_000, LocalDate.now(), "T").status());
        assertEquals(400, pedirLote(loja, 10, LocalDate.now().minusDays(1), "T").status());
        assertEquals(400, pedirLote(loja, 10, LocalDate.now(), "").status());
    }

    @Test
    @DisplayName("Empresa com nome repetido não herda lotes nem ESG da outra")
    void homonimaNaoHerdaDados() throws Exception {
        Conta loja = empresa();
        long loteId = pedirLote(loja, 50, LocalDate.now(), "T").corpo().get("id").asLong();
        enviar(patch("/api/empresa/lotes/" + loteId + "/retirada"), loja, null);
        JsonNode r = cadastrarEmpresa("Loja", "outra@x.com", "22222222000122").corpo();
        Conta homonima = new Conta(r.get("empresaId").asLong(), r.get("token").asText());

        assertTrue(enviar(get("/api/empresa/lotes"), homonima, null).corpo().isEmpty());
        assertEquals(0.0, petDoRelatorio(homonima));
        assertEquals(403, enviar(patch("/api/empresa/lotes/" + loteId + "/retirada"), homonima, null).status());
    }

    // ---------------------------------------------------------------- cadastro e ofertas

    @Test
    @DisplayName("Cadastro recusa CNPJ sem 14 dígitos")
    void cadastroInvalidoERecusado() throws Exception {
        assertEquals(400, cadastrarEmpresa("Letras", "letras@x.com", "abcdefgh").status());
    }

    @Test
    @DisplayName("Oferta recusa valores incoerentes em vez de salvar ou dar erro interno")
    void ofertaInvalidaERecusada() throws Exception {
        Conta loja = empresa();

        assertEquals(400, publicar(loja, "BRINDE", 5, "").status());
        assertEquals(400, publicar(loja, "CUPOM", 0, "").status());
        assertEquals(400, publicar(loja, "CASHBACK", 5, ",\"valorCashback\":5,\"percentualCashback\":10").status());
        assertEquals(400, publicar(loja, "CASHBACK", 5, ",\"valorCashback\":-5,\"percentualCashback\":10").status());
        assertEquals(400, publicar(loja, "CASHBACK", 5, ",\"percentualCashback\":100.9").status());
        assertEquals(400, publicar(loja, "CUPOM", 5, ",\"condicoes\":\"" + "a".repeat(300) + "\"").status());
    }

    @Test
    @DisplayName("Catálogo informa percentual e início da promoção e esconde ofertas vencidas")
    void catalogoMostraDadosDaOferta() throws Exception {
        Conta loja = empresa();
        String inicio = LocalDate.now().plusDays(3).toString();
        long id = publicar(loja, "CASHBACK", 5,
                ",\"percentualCashback\":10,\"promocional\":true,\"inicioValidade\":\"" + inicio + "\"")
                .corpo().get("id").asLong();

        JsonNode item = enviar(get("/api/ofertas"), null, null).corpo().get(0);
        assertEquals(10, item.path("percentualCashback").asInt());
        assertEquals(inicio, item.path("inicioValidade").asText());

        var oferta = repositorioOferta.findById(id).orElseThrow();
        oferta.setValidade(LocalDate.now().minusDays(1));
        repositorioOferta.save(oferta);
        assertTrue(enviar(get("/api/ofertas"), null, null).corpo().isEmpty());
    }

    @Test
    @DisplayName("Empresa repõe o estoque apenas das próprias ofertas")
    void empresaRepoeEstoque() throws Exception {
        Conta loja = empresa();
        long id = publicar(loja, "CUPOM", 1, "").corpo().get("id").asLong();

        Resposta reposta = enviar(patch("/api/empresa/ofertas/" + id + "/estoque?quantidade=4"), loja, null);
        assertEquals(200, reposta.status());
        assertEquals(5, reposta.corpo().get("estoque").asInt());
        assertEquals(400, enviar(patch("/api/empresa/ofertas/" + id + "/estoque?quantidade=-1"), loja, null).status());
    }
}
