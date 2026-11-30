package com.mandabaa.pontos.controlador;

import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.servico.ServicoBuscaPontos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Testes das rotas da US02 (o serviço é simulado). */
@WebMvcTest(ControladorPontoColeta.class)
@AutoConfigureMockMvc(addFilters = false)
class ControladorPontoColetaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ServicoBuscaPontos servicoBuscaPontos;

    @Test
    @DisplayName("GET /api/pontos/proximos devolve os pontos em JSON")
    void deveDevolverPontosProximos() throws Exception {
        when(servicoBuscaPontos.buscarProximos(-6.8, -35.0))
                .thenReturn(List.of(PontoColetaDTO.builder().nome("Cooperativa Verde").distanciaKm(0.3).build()));

        mockMvc.perform(get("/api/pontos/proximos").param("latitude", "-6.8").param("longitude", "-35.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Cooperativa Verde"))
                .andExpect(jsonPath("$[0].distanciaKm").value(0.3));
    }

    @Test
    @DisplayName("Latitude que não é número resulta em 400 com mensagem, e não em erro 500")
    void deveRecusarCoordenadaQueNaoENumero() throws Exception {
        mockMvc.perform(get("/api/pontos/proximos").param("latitude", "abc").param("longitude", "-35.0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Localização inválida."));
    }

    @Test
    @DisplayName("Erro de validação do serviço resulta em 400 com a mensagem")
    void deveDevolverErroDeValidacaoDoServico() throws Exception {
        when(servicoBuscaPontos.buscarPorLocalidade(null))
                .thenThrow(new IllegalArgumentException("Informe um bairro, cidade ou CEP com pelo menos 2 caracteres."));

        mockMvc.perform(get("/api/pontos/busca"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERRO"));
    }
}
