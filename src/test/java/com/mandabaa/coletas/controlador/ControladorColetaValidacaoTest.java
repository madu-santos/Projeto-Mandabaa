package com.mandabaa.coletas.controlador;

import com.mandabaa.coletas.dto.ColetaDTO;
import com.mandabaa.coletas.servico.ServicoColeta;
import com.mandabaa.comum.excecao.ManipuladorGlobalDeExcecoes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes da Pessoa 4 (Sprint 6) — Envio/recebimento de bônus e tratamento de entradas inválidas na API.
 */
@WebMvcTest(controllers = ControladorColeta.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ManipuladorGlobalDeExcecoes.class)
class ControladorColetaValidacaoTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ServicoColeta servicoColeta;

    @Test
    @DisplayName("US01 (Pessoa 4): Deve aceitar o campo bonusRecebido além de bonus no JSON de registro de coleta")
    void deveAceitarCampoBonusRecebidoNoRegistroDeColeta() throws Exception {
        // GIVEN
        when(servicoColeta.registrarEntregaValidada(1L, "Cooperativa Verde", 2.0, 25))
                .thenReturn(ColetaDTO.builder()
                        .id(10L)
                        .pontoColeta("Cooperativa Verde")
                        .dataEntrega(LocalDate.now())
                        .pesoKg(2.0)
                        .pontosRecebidos(100)
                        .bonusRecebido(25)
                        .build());

        // WHEN / THEN: reproduz o bug em que o frontend enviava "bonusRecebido" e o backend recebia null
        mockMvc.perform(post("/api/coletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":1,\"pontoColeta\":\"Cooperativa Verde\",\"pesoKg\":2.0,\"bonusRecebido\":25}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bonusRecebido").value(25));

        verify(servicoColeta).registrarEntregaValidada(1L, "Cooperativa Verde", 2.0, 25);
    }

    @Test
    @DisplayName("Pessoa 4: Entrada JSON malformada ou texto em campo numérico deve retornar HTTP 400 (e não 500)")
    void deveRetornar400QuandoJsonForInvalido() throws Exception {
        mockMvc.perform(post("/api/coletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":1,\"pontoColeta\":\"Centro\",\"pesoKg\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));
    }

    @Test
    @DisplayName("Pessoa 4: Parâmetro de rota com tipo inválido deve retornar HTTP 400 (e não 500)")
    void deveRetornar400QuandoIdNaRotaNaoForNumero() throws Exception {
        mockMvc.perform(get("/api/coletas/usuario/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));
    }
}
