package com.mandabaa.empresa.controlador;

import com.mandabaa.empresa.dto.EmpresaPublicaDTO;
import com.mandabaa.empresa.dto.RelatorioEsgDTO;
import com.mandabaa.empresa.dto.RespostaAuthEmpresaDTO;
import com.mandabaa.empresa.dto.SolicitacaoLoginEmpresaDTO;
import com.mandabaa.empresa.servico.ServicoEmpresa;
import com.mandabaa.seguranca.ConfiguracaoSeguranca;
import com.mandabaa.seguranca.ProvedorTokenJwt;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ControladorEmpresa.class)
@Import({ConfiguracaoSeguranca.class, ProvedorTokenJwt.class})
class ControladorEmpresaSegurancaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProvedorTokenJwt provedorTokenJwt;

    @MockBean
    private ServicoEmpresa servicoEmpresa;

    @Test
    @DisplayName("GET /api/empresas deve ser público para cidadãos consultarem parceiros")
    void deveListarEmpresasPublicamenteSemToken() throws Exception {
        when(servicoEmpresa.listarEmpresasPublicas()).thenReturn(List.of(
                EmpresaPublicaDTO.builder()
                        .id(1L)
                        .nomeFantasia("Supermercado Verde")
                        .ramoAtuacao("Varejo")
                        .totalOfertasDisponiveis(2)
                        .totalPetViabilizadoKg(15.0)
                        .build()
        ));

        mockMvc.perform(get("/api/empresas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nomeFantasia").value("Supermercado Verde"));
    }

    @Test
    @DisplayName("POST /api/empresa/auth/login deve ser público")
    void devePermitirLoginEmpresaSemToken() throws Exception {
        when(servicoEmpresa.autenticarEmpresa(any(SolicitacaoLoginEmpresaDTO.class)))
                .thenReturn(RespostaAuthEmpresaDTO.builder()
                        .empresaId(1L)
                        .nomeFantasia("Supermercado Verde")
                        .token("jwt.empresa")
                        .tipo("Bearer")
                        .build());

        mockMvc.perform(post("/api/empresa/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"verde@empresa.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt.empresa"));
    }

    @Test
    @DisplayName("GET /api/empresa/relatorio-esg deve retornar 401 sem token")
    void deveBloquearRelatorioEsgSemToken() throws Exception {
        mockMvc.perform(get("/api/empresa/relatorio-esg"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/empresa/relatorio-esg deve retornar 403 para usuário comum")
    void deveBloquearRelatorioEsgParaUsuarioComum() throws Exception {
        Usuario cidadao = Usuario.builder()
                .id(1L)
                .nome("Alex")
                .email("alex@mandabaa.com")
                .perfil(Perfil.USUARIO)
                .build();

        String token = provedorTokenJwt.gerarToken(cidadao);

        mockMvc.perform(get("/api/empresa/relatorio-esg")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/empresa/relatorio-esg deve retornar laudo exclusivo da empresa autenticada")
    void devePermitirRelatorioEsgExclusivoParaEmpresaAutenticada() throws Exception {
        Usuario empresa = Usuario.builder()
                .id(2L)
                .nome("EcoPlast Reciclagem")
                .email("ecoplast@empresa.com")
                .perfil(Perfil.EMPRESA)
                .build();

        String token = provedorTokenJwt.gerarToken(empresa);

        when(servicoEmpresa.gerarRelatorioEsg(2L)).thenReturn(
                RelatorioEsgDTO.builder()
                        .empresaId(2L)
                        .nomeFantasia("EcoPlast Reciclagem")
                        .codigoAutenticidadeCertificado("MDB-ESG-2-2026-ABCDEF12")
                        .totalPetRecolhidoKg(25.0)
                        .build()
        );

        // Mesmo que tente passar ?empresaId=1, deve prevalecer o ID 2 do token JWT autenticado
        mockMvc.perform(get("/api/empresa/relatorio-esg?empresaId=1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empresaId").value(2))
                .andExpect(jsonPath("$.nomeFantasia").value("EcoPlast Reciclagem"));
    }
}
