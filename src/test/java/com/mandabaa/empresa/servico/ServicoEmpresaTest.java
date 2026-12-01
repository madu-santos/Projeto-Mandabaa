package com.mandabaa.empresa.servico;

import com.mandabaa.carteira.entidade.Resgate;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.coletas.repositorio.RepositorioColeta;
import com.mandabaa.empresa.dto.NovaOfertaDTO;
import com.mandabaa.empresa.dto.RelatorioEsgDTO;
import com.mandabaa.empresa.dto.RespostaAuthEmpresaDTO;
import com.mandabaa.empresa.dto.RespostaValidacaoCupomDTO;
import com.mandabaa.empresa.dto.SolicitacaoCadastroEmpresaDTO;
import com.mandabaa.empresa.dto.SolicitacaoLoginEmpresaDTO;
import com.mandabaa.empresa.dto.ValidacaoCupomDTO;
import com.mandabaa.empresa.entidade.Empresa;
import com.mandabaa.empresa.repositorio.RepositorioEmpresa;
import com.mandabaa.empresa.repositorio.RepositorioOrdemColetaLote;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.seguranca.ProvedorTokenJwt;
import com.mandabaa.usuarios.entidade.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicoEmpresaTest {

    @Mock
    private RepositorioOferta repositorioOferta;

    @Mock
    private RepositorioResgate repositorioResgate;

    @Mock
    private RepositorioColeta repositorioColeta;

    @Mock
    private RepositorioOrdemColetaLote repositorioOrdemColetaLote;

    @Mock
    private RepositorioEmpresa repositorioEmpresa;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ProvedorTokenJwt provedorTokenJwt;

    @InjectMocks
    private ServicoEmpresa servicoEmpresa;

    @Test
    @DisplayName("Deve autenticar empresa parceira com senha BCrypt e retornar JWT")
    void deveAutenticarEmpresaComSucesso() {
        Empresa empresa = Empresa.builder()
                .id(10L)
                .nomeFantasia("Supermercado Verde")
                .email("verde@empresa.com")
                .senha("$2a$10$hashDeTeste")
                .cnpj("12345678000199")
                .build();

        when(repositorioEmpresa.findByEmail("verde@empresa.com")).thenReturn(Optional.of(empresa));
        when(passwordEncoder.matches("123456", "$2a$10$hashDeTeste")).thenReturn(true);
        when(provedorTokenJwt.gerarToken(any(Usuario.class))).thenReturn("jwt.empresa.token");

        RespostaAuthEmpresaDTO resposta = servicoEmpresa.autenticarEmpresa(
                new SolicitacaoLoginEmpresaDTO("verde@empresa.com", "123456"));

        assertNotNull(resposta);
        assertEquals(10L, resposta.getEmpresaId());
        assertEquals("Supermercado Verde", resposta.getNomeFantasia());
        assertEquals("jwt.empresa.token", resposta.getToken());
        assertEquals("Bearer", resposta.getTipo());
    }

    @Test
    @DisplayName("Deve cadastrar nova empresa parceira com senha criptografada e JWT")
    void deveCadastrarNovaEmpresa() {
        when(repositorioEmpresa.existsByEmail("nova@empresa.com")).thenReturn(false);
        when(repositorioEmpresa.existsByCnpj("99888777000166")).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("$2a$10$hashNova");
        when(provedorTokenJwt.gerarToken(any(Usuario.class))).thenReturn("jwt.nova.token");
        when(repositorioEmpresa.save(any(Empresa.class))).thenAnswer(i -> {
            Empresa e = i.getArgument(0);
            e.setId(20L);
            return e;
        });

        SolicitacaoCadastroEmpresaDTO dto = new SolicitacaoCadastroEmpresaDTO(
                "Nova Eco", "Nova Eco Ltda", "99888777000166", "nova@empresa.com", "senha123", "Recicladora", "Descrição teste");

        RespostaAuthEmpresaDTO resposta = servicoEmpresa.cadastrarEmpresa(dto);

        assertNotNull(resposta);
        assertEquals(20L, resposta.getEmpresaId());
        assertEquals("Nova Eco", resposta.getNomeFantasia());
        assertEquals("jwt.nova.token", resposta.getToken());
        verify(passwordEncoder).encode("senha123");
        verify(repositorioEmpresa).save(any(Empresa.class));
    }

    @Test
    @DisplayName("Deve cadastrar nova oferta pela empresa parceira com sucesso")
    void deveCadastrarNovaOfertaComSucesso() {
        NovaOfertaDTO dto = NovaOfertaDTO.builder()
                .parceiro("Supermercado Eco")
                .titulo("Desconto 15%")
                .descricao("Em compras acima de R$ 50")
                .condicoes("Não cumulativo")
                .tipo("CUPOM")
                .custoPontos(600)
                .estoque(20)
                .validade(LocalDate.now().plusDays(30))
                .build();

        when(repositorioOferta.save(any(Oferta.class))).thenAnswer(i -> {
            Oferta o = i.getArgument(0);
            o.setId(101L);
            return o;
        });

        Oferta resultado = servicoEmpresa.cadastrarOferta(dto);

        assertNotNull(resultado);
        assertEquals("Supermercado Eco", resultado.getParceiro());
        assertEquals("Desconto 15%", resultado.getTitulo());
        assertEquals(600, resultado.getCustoPontos());
        assertEquals(20, resultado.getEstoque());
        assertTrue(resultado.getAtiva());
        verify(repositorioOferta).save(any(Oferta.class));
    }

    @Test
    @DisplayName("Deve validar cupom disponível e alterar situação para UTILIZADO")
    void deveValidarCupomDisponivelComSucesso() {
        Oferta oferta = Oferta.builder().titulo("Cupom 10%").parceiro("Loja Verde").build();
        Resgate resgate = Resgate.builder()
                .id(1L)
                .codigoComprovante("MANDABAA-TESTE")
                .situacao("DISPONIVEL")
                .tipo("CUPOM")
                .pontosDescontados(500)
                .oferta(oferta)
                .build();

        when(repositorioResgate.findByCodigoComprovante("MANDABAA-TESTE")).thenReturn(Optional.of(resgate));

        RespostaValidacaoCupomDTO resposta = servicoEmpresa.validarCupom(new ValidacaoCupomDTO("MANDABAA-TESTE", "Loja Verde"));

        assertTrue(resposta.isValido());
        assertEquals("UTILIZADO", resposta.getSituacaoAtual());
        assertEquals("UTILIZADO", resgate.getSituacao());
        verify(repositorioResgate).save(resgate);
    }

    @Test
    @DisplayName("Deve gerar relatório ESG e Certificado nominal exclusivo para a empresa")
    void deveGerarRelatorioEsgExclusivoDaEmpresa() {
        Empresa empresa = Empresa.builder()
                .id(5L)
                .nomeFantasia("Loja Sustentável")
                .razaoSocial("Loja Sustentável S/A")
                .cnpj("11222333000144")
                .build();

        Oferta oferta = Oferta.builder().id(1L).parceiro("Loja Sustentável").build();
        Resgate resgate = Resgate.builder().id(10L).oferta(oferta).pontosDescontados(1000).situacao("UTILIZADO").build();

        when(repositorioEmpresa.findById(5L)).thenReturn(Optional.of(empresa));
        when(repositorioOferta.findAll()).thenReturn(List.of(oferta));
        when(repositorioResgate.findAll()).thenReturn(List.of(resgate));
        when(repositorioOrdemColetaLote.findAll()).thenReturn(Collections.emptyList());

        RelatorioEsgDTO relatorio = servicoEmpresa.gerarRelatorioEsg(5L);

        assertNotNull(relatorio);
        assertEquals(5L, relatorio.getEmpresaId());
        assertEquals("Loja Sustentável", relatorio.getNomeFantasia());
        assertEquals(20.0, relatorio.getTotalPetRecolhidoKg());
        assertEquals(30.0, relatorio.getCo2EvitadoKg());
        assertEquals(112.0, relatorio.getEnergiaPoupadaKwh());
        assertEquals(300.0, relatorio.getAguaEconomizadaLitros());
        assertNotNull(relatorio.getCodigoAutenticidadeCertificado());
    }
}
