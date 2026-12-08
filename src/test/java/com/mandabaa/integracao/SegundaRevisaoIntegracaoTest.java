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

/** Reproduz os problemas da segunda revisão do sistema. Escritos antes das correções (fase RED). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegundaRevisaoIntegracaoTest {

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

    private Resposta cidadaoNovo(String nome, String email) throws Exception {
        return enviar(post("/api/auth/cadastro"), null,
                "{\"nome\":\"" + nome + "\",\"email\":\"" + email + "\",\"senha\":\"123456\"}");
    }

    @Test
    @DisplayName("Pessoas diferentes resgatam ao mesmo tempo quando há estoque")
    void resgatesLegitimosSimultaneosPassam() throws Exception {
        Conta loja = empresa();
        long ofertaId = publicar(loja, "CUPOM", 50, "").corpo().get("id").asLong();
        List<Conta> pessoas = new ArrayList<>();
        for (int i = 0; i < PEDIDOS_SIMULTANEOS; i++) {
            pessoas.add(cidadao("p" + i + "@x.com", 10));
        }
        java.util.concurrent.atomic.AtomicInteger vez = new java.util.concurrent.atomic.AtomicInteger();

        List<Resposta> respostas = aoMesmoTempo(() -> resgatar(pessoas.get(vez.getAndIncrement()), ofertaId));

        assertEquals(PEDIDOS_SIMULTANEOS, respostas.stream().filter(r -> r.status() == 201).count());
        assertEquals(42, repositorioOferta.findById(ofertaId).orElseThrow().getEstoque());
    }

    @Test
    @DisplayName("Empresa não expira cupom que ainda está na validade")
    void empresaNaoExpiraCupomValido() throws Exception {
        Conta loja = empresa();
        long ofertaId = publicar(loja, "CUPOM", 5, "").corpo().get("id").asLong();
        long resgateId = resgatar(cidadao("alex@x.com", 10), ofertaId).corpo().get("resgateId").asLong();

        assertEquals(400, enviar(patch("/api/resgates/" + resgateId + "/situacao"), loja,
                "{\"situacao\":\"EXPIRADO\"}").status());
    }

    @Test
    @DisplayName("Textos longos demais são recusados com mensagem, sem erro interno")
    void textosLongosRecebem400() throws Exception {
        String longo = "a".repeat(300);
        Conta loja = empresa();
        long ofertaId = publicar(loja, "CASHBACK", 5, ",\"valorCashback\":2").corpo().get("id").asLong();
        Conta alex = cidadao("alex@x.com", 10);

        assertEquals(400, cidadaoNovo(longo, "l@x.com").status());
        assertEquals(400, enviar(post("/api/resgates"), alex, "{\"usuarioId\":" + alex.id() + ",\"ofertaId\":"
                + ofertaId + ",\"tipo\":\"CASHBACK\",\"chavePix\":\"" + longo + "@x.com\"}").status());
        assertEquals(400, enviar(post("/api/empresa/auth/cadastro"), null, "{\"nomeFantasia\":\"Longa\",\"cnpj\":"
                + "\"33333333000133\",\"email\":\"g@x.com\",\"senha\":\"123456\",\"descricao\":\"" + longo + "\"}").status());
    }

    @Test
    @DisplayName("Cadastros simultâneos com o mesmo e-mail não geram erro interno")
    void cadastroSimultaneoNaoDaErroInterno() throws Exception {
        List<Resposta> respostas = aoMesmoTempo(() -> cidadaoNovo("Dup", "dup@x.com"));

        assertEquals(1, respostas.stream().filter(r -> r.status() == 201).count());
        assertTrue(respostas.stream().noneMatch(r -> r.status() >= 500));
    }

    @Test
    @DisplayName("Após cinco senhas erradas o login é bloqueado por um tempo")
    void loginBloqueiaTentativasSeguidas() throws Exception {
        cidadaoNovo("Pessoa", "bloqueio@x.com");
        cadastrarEmpresa("Bloqueada", "bloqueada@x.com", "44444444000144");

        for (String[] alvo : new String[][] {{"/api/auth/login", "bloqueio@x.com"},
                {"/api/empresa/auth/login", "bloqueada@x.com"}}) {
            for (int i = 0; i < 5; i++) {
                enviar(post(alvo[0]), null, "{\"login\":\"" + alvo[1] + "\",\"senha\":\"errada\"}");
            }
            assertEquals(429, enviar(post(alvo[0]), null,
                    "{\"login\":\"" + alvo[1] + "\",\"senha\":\"123456\"}").status());
        }
    }

    @Test
    @DisplayName("E-mail sem usuário ou domínio é recusado")
    void emailIncompletoERecusado() throws Exception {
        assertEquals(400, cidadaoNovo("Pessoa", "@").status());
        assertEquals(400, cidadaoNovo("Pessoa", "sem-ponto@").status());
        assertEquals(400, cadastrarEmpresa("Loja2", "@", "55555555000155").status());
    }

    @Test
    @DisplayName("Chave PIX precisa ter um formato reconhecido")
    void chavePixPrecisaSerValida() throws Exception {
        Conta loja = empresa();
        long ofertaId = publicar(loja, "CASHBACK", 5, ",\"valorCashback\":2").corpo().get("id").asLong();
        Conta alex = cidadao("alex@x.com", 10);
        String pedido = "{\"usuarioId\":" + alex.id() + ",\"ofertaId\":" + ofertaId + ",\"tipo\":\"CASHBACK\",\"chavePix\":\"";

        assertEquals(400, enviar(post("/api/resgates"), alex, pedido + "qualquer coisa\"}").status());
        assertEquals(201, enviar(post("/api/resgates"), alex, pedido + "(83) 99999-1234\"}").status());
        assertEquals(201, enviar(post("/api/resgates"), alex,
                pedido + "123e4567-e89b-12d3-a456-426614174000\"}").status());
    }

    @Test
    @DisplayName("Entrega que não rende nenhum ponto é recusada")
    void entregaSemPontosERecusada() throws Exception {
        Conta alex = cidadao("alex@x.com", 1);

        assertEquals(400, enviar(post("/api/coletas"), alex,
                "{\"usuarioId\":" + alex.id() + ",\"pontoColeta\":\"P\",\"pesoKg\":0.001}").status());
    }

    @Test
    @DisplayName("Empresa com nome repetido recebe um nome que a diferencia")
    void nomeRepetidoGanhaDiferenciador() throws Exception {
        empresa();

        String nome = cadastrarEmpresa("loja", "outra@x.com", "22222222000122").corpo().get("nomeFantasia").asText();

        assertEquals("loja (CNPJ final 000122)", nome);
    }
}
