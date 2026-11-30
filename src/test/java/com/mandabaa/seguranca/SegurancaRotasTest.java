package com.mandabaa.seguranca;

import com.mandabaa.carteira.controlador.ControladorCarteira;
import com.mandabaa.carteira.dto.CarteiraDTO;
import com.mandabaa.carteira.servico.ServicoCarteira;
import com.mandabaa.parceiros.controlador.ControladorGestaoOfertas;
import com.mandabaa.parceiros.servico.ServicoGestaoOfertas;
import com.mandabaa.pontos.controlador.ControladorPontoColeta;
import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.servico.ServicoBuscaPontos;
import com.mandabaa.usuarios.controlador.ControladorAuth;
import com.mandabaa.usuarios.dto.RespostaAuthDTO;
import com.mandabaa.usuarios.dto.SolicitacaoLoginDTO;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import com.mandabaa.usuarios.servico.ServicoAutenticacao;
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

/**
 * Testes de segurança, permissões de rotas e integração com JWT (Sprint 6 - Pessoa 3).
 */
@WebMvcTest(controllers = {
        ControladorAuth.class,
        ControladorPontoColeta.class,
        ControladorCarteira.class,
        ControladorGestaoOfertas.class
})
@Import({ConfiguracaoSeguranca.class, ProvedorTokenJwt.class})
class SegurancaRotasTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProvedorTokenJwt provedorTokenJwt;

    @MockBean
    private ServicoAutenticacao servicoAutenticacao;

    @MockBean
    private ServicoBuscaPontos servicoBuscaPontos;

    @MockBean
    private ServicoCarteira servicoCarteira;

    @MockBean
    private ServicoGestaoOfertas servicoGestaoOfertas;

    @Test
    @DisplayName("Segurança - Rotas públicas de autenticação devem ser acessíveis sem token")
    void rotasDeAutenticacaoDevemSerPublicas() throws Exception {
        when(servicoAutenticacao.autenticar(any(SolicitacaoLoginDTO.class)))
                .thenReturn(RespostaAuthDTO.builder()
                        .usuarioId(1L)
                        .nome("Alex Silva")
                        .token("mocked.jwt.token")
                        .tipo("Bearer")
                        .perfil(Perfil.USUARIO)
                        .build());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"alex@mandabaa.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mocked.jwt.token"))
                .andExpect(jsonPath("$.tipo").value("Bearer"));
    }

    @Test
    @DisplayName("Segurança - Rotas de pontos de coleta (US02 e US08) devem ser públicas")
    void rotasDePontosDevemSerPublicas() throws Exception {
        when(servicoBuscaPontos.buscarPorId(1L))
                .thenReturn(PontoColetaDTO.builder()
                        .id(1L)
                        .nome("Cooperativa Verde")
                        .build());

        mockMvc.perform(get("/api/pontos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Cooperativa Verde"));
    }

    @Test
    @DisplayName("Segurança - Rota protegida deve retornar 401 Unauthorized quando token não for enviado")
    void rotaProtegidaDeveRetornar401SemToken() throws Exception {
        mockMvc.perform(get("/api/carteira/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("ERRO"))
                .andExpect(jsonPath("$.mensagem").value("Acesso não autorizado. Token JWT ausente ou inválido."));
    }

    @Test
    @DisplayName("Segurança - Rota protegida deve aceitar requisição com Bearer Token JWT válido")
    void rotaProtegidaDeveAceitarTokenValido() throws Exception {
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email("alex@mandabaa.com")
                .perfil(Perfil.USUARIO)
                .build();

        String token = provedorTokenJwt.gerarToken(usuario);

        when(servicoCarteira.consultarCarteira(1L))
                .thenReturn(CarteiraDTO.builder().usuarioId(1L).saldoPontos(1250).build());

        mockMvc.perform(get("/api/carteira/1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuarioId").value(1))
                .andExpect(jsonPath("$.saldoPontos").value(1250));
    }

    @Test
    @DisplayName("Segurança - Usuário com perfil USUARIO não deve acessar rotas de EMPRESA (403 Forbidden)")
    void usuarioNaoDeveAcessarRotasEmpresariais() throws Exception {
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email("alex@mandabaa.com")
                .perfil(Perfil.USUARIO)
                .build();

        String token = provedorTokenJwt.gerarToken(usuario);

        mockMvc.perform(get("/api/empresas/1/ofertas")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value("ERRO"))
                .andExpect(jsonPath("$.mensagem").value("Acesso negado. Seu perfil não tem permissão para acessar este recurso."));
    }

    @Test
    @DisplayName("Segurança - Usuário com perfil EMPRESA deve acessar rotas de gestão de ofertas")
    void empresaDeveAcessarRotasEmpresariais() throws Exception {
        Usuario empresa = Usuario.builder()
                .id(7L)
                .nome("Mercado Verde")
                .email("contato@verde.com")
                .perfil(Perfil.EMPRESA)
                .build();

        String token = provedorTokenJwt.gerarToken(empresa);

        when(servicoGestaoOfertas.listarOfertasDaEmpresa(7L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/empresas/7/ofertas")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}
