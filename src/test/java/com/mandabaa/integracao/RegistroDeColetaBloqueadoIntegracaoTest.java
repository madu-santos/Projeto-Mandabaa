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
@SpringBootTest(properties = "mandabaa.coletas.registro-pelo-cidadao=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistroDeColetaBloqueadoIntegracaoTest {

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

    @Test
    @DisplayName("Por padrão o cidadão não registra a própria entrega")
    void cidadaoNaoCreditaPontosParaSi() throws Exception {
        Conta alex = cidadao("alex@x.com", 100);

        assertEquals(0, repositorioColeta.count());
        assertEquals(0, repositorioUsuario.findById(alex.id()).orElseThrow().getSaldoPontos());
    }
}
