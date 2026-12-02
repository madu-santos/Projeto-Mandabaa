package com.mandabaa.integracao;

import com.mandabaa.pontos.entidade.PontoColeta;
import com.mandabaa.pontos.repositorio.RepositorioPontoColeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração da US02 (Busca de Pontos de Coleta) e US08 (Verificação de Pontos),
 * consultando registros reais persistidos no banco de dados sem exigir login.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PontosColetaIntegracaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RepositorioPontoColeta repositorioPontoColeta;

    private PontoColeta pontoVerificadoProximo;
    private PontoColeta pontoNaoVerificado;

    @BeforeEach
    void prepararPontos() {
        repositorioPontoColeta.deleteAll();

        pontoVerificadoProximo = repositorioPontoColeta.save(PontoColeta.builder()
                .nome("Cooperativa Verde")
                .endereco("Rua das Garrafas, 100")
                .bairro("Centro")
                .cidade("Rio Tinto")
                .cep("58297-000")
                .latitude(-6.8045)
                .longitude(-35.0790)
                .diasFuncionamento("MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY")
                .horarioAbertura(LocalTime.of(8, 0))
                .horarioFechamento(LocalTime.of(17, 0))
                .condicoesRecebimento("Garrafas PET limpas")
                .limiteEntregaKg(20.0)
                .verificado(true)
                .dataVerificacao(LocalDate.now().minusDays(10))
                .origemDados("Cadastro da cooperativa")
                .dataAtualizacao(LocalDate.now().minusDays(5))
                .itensVerificados("Balança certificada e horário")
                .responsavelVerificacao("Supervisão Técnica Mandabaa")
                .canalContato("suporte@mandabaa.com")
                .build());

        pontoNaoVerificado = repositorioPontoColeta.save(PontoColeta.builder()
                .nome("Ecoponto Central")
                .endereco("Praça do Mercado, 25")
                .bairro("Vila Regina")
                .cidade("Rio Tinto")
                .cep("58297-000")
                .latitude(-6.8105)
                .longitude(-35.0720)
                .verificado(false)
                .origemDados("Levantamento comunitário")
                .dataAtualizacao(LocalDate.now().minusDays(120))
                .responsavelVerificacao("Comunidade Local")
                .canalContato("ouvidoria@mandabaa.com")
                .build());

        // Ponto distante (> 10 km, em João Pessoa) para validar o filtro de raio
        repositorioPontoColeta.save(PontoColeta.builder()
                .nome("Recicla Capital")
                .endereco("Av. das Águas, 500")
                .bairro("Mangabeira")
                .cidade("João Pessoa")
                .cep("58000-000")
                .latitude(-7.1195)
                .longitude(-34.8450)
                .verificado(true)
                .dataVerificacao(LocalDate.now().minusDays(20))
                .dataAtualizacao(LocalDate.now().minusDays(3))
                .build());
    }

    @Test
    @DisplayName("Integração US02 - Busca por proximidade deve retornar apenas pontos no raio de 10 km ordenados por distância")
    void deveBuscarPontosProximosNoBancoOrdenadosPorDistancia() throws Exception {
        mockMvc.perform(get("/api/pontos/proximos")
                        .param("latitude", "-6.8046")
                        .param("longitude", "-35.0791"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nome").value("Cooperativa Verde"))
                .andExpect(jsonPath("$[1].nome").value("Ecoponto Central"));
    }

    @Test
    @DisplayName("Integração US02 - Busca manual por cidade ou CEP deve funcionar sem login")
    void deveBuscarPontosPorLocalidadeECep() throws Exception {
        mockMvc.perform(get("/api/pontos/busca").param("termo", "João Pessoa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Recicla Capital"));

        mockMvc.perform(get("/api/pontos/busca").param("termo", "58297-000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("Integração US08 - Detalhe de ponto deve retornar dados completos de auditoria e verificação")
    void deveRetornarDetalhesDeVerificacaoDoPonto() throws Exception {
        mockMvc.perform(get("/api/pontos/" + pontoVerificadoProximo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificado").value(true))
                .andExpect(jsonPath("$.responsavelVerificacao").value("Supervisão Técnica Mandabaa"))
                .andExpect(jsonPath("$.canalContato").value("suporte@mandabaa.com"))
                .andExpect(jsonPath("$.itensVerificados", containsString("Balança")));

        mockMvc.perform(get("/api/pontos/" + pontoNaoVerificado.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificado").value(false))
                .andExpect(jsonPath("$.dadosDesatualizados").value(true));
    }

    @Test
    @DisplayName("Integração US02/US08 - Ponto inexistente deve retornar 404 e parâmetros inválidos devem retornar 400")
    void deveTratarErrosDeConsultaDePontos() throws Exception {
        mockMvc.perform(get("/api/pontos/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("ERRO"));

        mockMvc.perform(get("/api/pontos/proximos")
                        .param("latitude", "abc")
                        .param("longitude", "-35.07"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));

        mockMvc.perform(get("/api/pontos/busca").param("termo", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));
    }
}
