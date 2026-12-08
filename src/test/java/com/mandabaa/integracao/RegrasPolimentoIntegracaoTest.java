package com.mandabaa.integracao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.coletas.repositorio.RepositorioColeta;
import com.mandabaa.empresa.repositorio.RepositorioEmpresa;
import com.mandabaa.empresa.repositorio.RepositorioOrdemColetaLote;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.pontos.entidade.PontoColeta;
import com.mandabaa.pontos.repositorio.RepositorioPontoColeta;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Regras de cashback, custo, lotes, ESG, edição de oferta e cadastro. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegrasPolimentoIntegracaoTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper json;
    @Autowired private RepositorioResgate repositorioResgate;
    @Autowired private RepositorioColeta repositorioColeta;
    @Autowired private RepositorioOrdemColetaLote repositorioOrdemColetaLote;
    @Autowired private RepositorioOferta repositorioOferta;
    @Autowired private RepositorioEmpresa repositorioEmpresa;
    @Autowired private RepositorioUsuario repositorioUsuario;
    @Autowired private RepositorioPontoColeta repositorioPontoColeta;

    private record Conta(long id, String token) { }

    private record Resposta(int status, JsonNode corpo) { }

    @BeforeEach
    void preparar() {
        limpar();
        repositorioPontoColeta.save(ponto("Ponto Verificado", true));
        repositorioPontoColeta.save(ponto("Ponto Sem Vistoria", false));
    }

    @AfterEach
    void limpar() {
        repositorioResgate.deleteAll();
        repositorioColeta.deleteAll();
        repositorioOrdemColetaLote.deleteAll();
        repositorioOferta.deleteAll();
        repositorioEmpresa.deleteAll();
        repositorioUsuario.deleteAll();
        repositorioPontoColeta.deleteAll();
    }

    @Test
    @DisplayName("Cashback em reais segue 100 pontos = R$ 2,00")
    void cashbackSegueRegraOficial() throws Exception {
        Conta loja = empresa();

        assertEquals(400, publicar(loja, "CASHBACK", 50, ",\"valorCashback\":1000").status());
        assertEquals(400, publicar(loja, "CASHBACK", 100, ",\"valorCashback\":1").status());
        assertEquals(201, publicar(loja, "CASHBACK", 250, ",\"valorCashback\":5").status());
        assertEquals(201, publicar(loja, "CASHBACK", 100, ",\"percentualCashback\":10").status());
    }

    @Test
    @DisplayName("Custo em pontos e validade têm limites no servidor")
    void custoEValidadeTemLimites() throws Exception {
        Conta loja = empresa();

        assertEquals(400, publicar(loja, "CUPOM", 1, "").status());
        assertEquals(400, publicar(loja, "CUPOM", 73, "").status());
        assertEquals(400, publicar(loja, "CUPOM", 2_000_000_000, "").status());
        assertEquals(400, enviar(post("/api/empresa/ofertas"), loja,
                corpoOferta("CUPOM", 100, LocalDate.now().plusYears(6), "")).status());
    }

    @Test
    @DisplayName("Lote exige ponto verificado e só é confirmado a partir da data prevista")
    void loteExigePontoVerificadoEData() throws Exception {
        Conta loja = empresa();

        assertEquals(400, pedirLote(loja, "Ponto Sem Vistoria", 10, LocalDate.now()).status());

        long futuro = pedirLote(loja, "Ponto Verificado", 10, LocalDate.now().plusDays(2)).corpo().get("id").asLong();
        assertEquals(400, enviar(patch("/api/empresa/lotes/" + futuro + "/retirada"), loja, null).status());

        JsonNode pontos = enviar(get("/api/empresa/lotes/pontos"), loja, null).corpo();
        assertEquals(1, pontos.size());
        assertEquals("Ponto Verificado", pontos.get(0).asText());
    }

    @Test
    @DisplayName("ESG não soma duas vezes o PET dos benefícios e dos lotes")
    void esgNaoContaDuasVezes() throws Exception {
        Conta loja = empresa();
        long oferta = publicar(loja, "CUPOM", 100, "").corpo().get("id").asLong();
        Conta pessoa = cidadao(10);
        String codigo = resgatar(pessoa, oferta).corpo().get("codigoComprovante").asText();

        // Código digitado com espaços também vale
        String comEspacos = codigo.substring(0, 4) + " " + codigo.substring(4);
        assertEquals(true, enviar(post("/api/empresa/cupons/validar"), loja,
                "{\"codigoComprovante\":\"" + comEspacos + "\"}").corpo().get("valido").asBoolean());

        long lote = pedirLote(loja, "Ponto Verificado", 50, LocalDate.now()).corpo().get("id").asLong();
        assertEquals(200, enviar(patch("/api/empresa/lotes/" + lote + "/retirada"), loja, null).status());

        JsonNode esg = enviar(get("/api/empresa/relatorio-esg"), loja, null).corpo();
        assertEquals(2.0, esg.get("petViaBeneficiosKg").asDouble());
        assertEquals(50.0, esg.get("petViaLotesKg").asDouble());
        assertEquals(50.0, esg.get("totalPetRecolhidoKg").asDouble());
    }

    @Test
    @DisplayName("Oferta já resgatada não muda o que o cidadão contratou")
    void edicaoDeOferta() throws Exception {
        Conta loja = empresa();
        long id = publicar(loja, "CUPOM", 100, "").corpo().get("id").asLong();
        LocalDate validade = LocalDate.now().plusDays(30);

        Resposta antes = editar(loja, id, corpoOferta("CUPOM", 200, validade, ""));
        assertEquals(200, antes.status());
        assertEquals(200, antes.corpo().get("custoPontos").asInt());

        assertEquals(201, resgatar(cidadao(10), id).status());

        assertEquals(400, editar(loja, id, corpoOferta("CUPOM", 300, validade, "")).status());
        assertEquals(400, editar(loja, id, corpoOferta("CUPOM", 200, validade.minusDays(1), "")).status());
        assertEquals(200, editar(loja, id, corpoOferta("CUPOM", 200, validade.plusDays(10), "")).status());

        Conta outra = empresa("Outra Loja", "outra@x.com", "22222222000122");
        assertEquals(403, editar(outra, id, corpoOferta("CUPOM", 200, validade.plusDays(10), "")).status());
    }

    @Test
    @DisplayName("Meus resgates informa a validade do benefício")
    void resgateInformaValidade() throws Exception {
        Conta loja = empresa();
        long id = publicar(loja, "CUPOM", 100, "").corpo().get("id").asLong();
        Conta pessoa = cidadao(10);
        resgatar(pessoa, id);

        JsonNode lista = enviar(get("/api/resgates/usuario/" + pessoa.id()), pessoa, null).corpo();
        assertEquals(LocalDate.now().plusDays(30).toString(), lista.get(0).get("validade").asText());
    }

    @Test
    @DisplayName("Cadastro recusa senha curta, nome da plataforma e a rota antiga sem login")
    void cadastroComRestricoes() throws Exception {
        assertEquals(400, enviar(post("/api/auth/cadastro"), null,
                "{\"nome\":\"Pessoa\",\"email\":\"p@x.com\",\"senha\":\"12345\"}").status());
        assertEquals(400, cadastrarEmpresa("Mandabaa Cashback", "m@x.com", "33333333000133", "123456").status());
        assertEquals(400, cadastrarEmpresa("Loja", "n@x.com", "44444444000144", "12345").status());
        assertEquals(401, enviar(post("/api/empresas"), null, "{\"nome\":\"Anonima\"}").status());
    }

    @Test
    @DisplayName("Arquivo inexistente responde 404, não erro interno")
    void faviconInexistente() throws Exception {
        assertEquals(404, mockMvc.perform(get("/favicon.ico")).andReturn().getResponse().getStatus());
    }

    // ---------------------------------------------------------------- apoio

    private static PontoColeta ponto(String nome, boolean verificado) {
        return PontoColeta.builder().nome(nome).endereco("Rua A").cidade("Rio Tinto").verificado(verificado).build();
    }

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

    private Resposta cadastrarEmpresa(String nome, String email, String cnpj, String senha) throws Exception {
        return enviar(post("/api/empresa/auth/cadastro"), null, "{\"nomeFantasia\":\"" + nome + "\",\"cnpj\":\""
                + cnpj + "\",\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}");
    }

    private Conta empresa(String nome, String email, String cnpj) throws Exception {
        JsonNode r = cadastrarEmpresa(nome, email, cnpj, "123456").corpo();
        return new Conta(r.get("empresaId").asLong(), r.get("token").asText());
    }

    private Conta empresa() throws Exception {
        return empresa("Loja", "loja@x.com", "11111111000111");
    }

    private Conta cidadao(double kg) throws Exception {
        JsonNode r = enviar(post("/api/auth/cadastro"), null,
                "{\"nome\":\"Pessoa\",\"email\":\"pessoa@x.com\",\"senha\":\"123456\"}").corpo();
        Conta conta = new Conta(r.get("usuarioId").asLong(), r.get("token").asText());
        enviar(post("/api/coletas"), conta,
                "{\"usuarioId\":" + conta.id() + ",\"pontoColeta\":\"P\",\"pesoKg\":" + kg + ",\"bonus\":0}");
        return conta;
    }

    private String corpoOferta(String tipo, int custo, LocalDate validade, String extra) {
        return "{\"titulo\":\"T\",\"descricao\":\"D\",\"tipo\":\"" + tipo + "\",\"custoPontos\":" + custo
                + ",\"estoque\":5,\"validade\":\"" + validade + "\"" + extra + "}";
    }

    private Resposta publicar(Conta loja, String tipo, int custo, String extra) throws Exception {
        return enviar(post("/api/empresa/ofertas"), loja,
                corpoOferta(tipo, custo, LocalDate.now().plusDays(30), extra));
    }

    private Resposta editar(Conta loja, long ofertaId, String corpo) throws Exception {
        return enviar(put("/api/empresa/ofertas/" + ofertaId), loja, corpo);
    }

    private Resposta resgatar(Conta pessoa, long ofertaId) throws Exception {
        return enviar(post("/api/resgates"), pessoa,
                "{\"usuarioId\":" + pessoa.id() + ",\"ofertaId\":" + ofertaId + ",\"tipo\":\"CUPOM\"}");
    }

    private Resposta pedirLote(Conta loja, String ponto, double peso, LocalDate data) throws Exception {
        return enviar(post("/api/empresa/lotes"), loja, "{\"pontoColeta\":\"" + ponto + "\",\"pesoKg\":" + peso
                + ",\"dataPrevista\":\"" + data + "\",\"transportadora\":\"Trans\"}");
    }
}
