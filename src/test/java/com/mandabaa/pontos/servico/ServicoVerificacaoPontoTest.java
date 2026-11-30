package com.mandabaa.pontos.servico;

import com.mandabaa.comum.excecao.RecursoNaoEncontradoExcecao;
import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.entidade.PontoColeta;
import com.mandabaa.pontos.repositorio.RepositorioPontoColeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * TDD Fase RED — US08 (Consulta da Situação de Verificação dos Pontos de Coleta).
 * Pessoa 3 — Sprint 6.
 */
@ExtendWith(MockitoExtension.class)
class ServicoVerificacaoPontoTest {

    private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");
    private static final Instant AGORA = Instant.parse("2026-12-02T13:00:00Z");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);

    @Mock
    private RepositorioPontoColeta repositorioPontoColeta;

    private ServicoBuscaPontos servicoBuscaPontos;

    @BeforeEach
    void setup() {
        servicoBuscaPontos = new ServicoBuscaPontos(repositorioPontoColeta, Clock.fixed(AGORA, FUSO));
    }

    @Test
    @DisplayName("US08 - Deve consultar com sucesso a situação de verificação de um ponto existente e verificado")
    void deveConsultarSituacaoDePontoVerificadoComSucesso() {
        // GIVEN: um ponto de coleta existente no banco com auditoria presencial confirmada (verificado = true)
        Long pontoId = 1L;
        PontoColeta pontoVerificado = PontoColeta.builder()
                .id(pontoId)
                .nome("Cooperativa Verde")
                .endereco("Rua das Garrafas, 100")
                .bairro("Centro")
                .cidade("Rio Tinto")
                .cep("58297-000")
                .diasFuncionamento("MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY")
                .horarioAbertura(LocalTime.of(8, 0))
                .horarioFechamento(LocalTime.of(17, 0))
                .condicoesRecebimento("Garrafas limpas e sem tampa")
                .limiteEntregaKg(20.0)
                .verificado(true)
                .dataVerificacao(HOJE.minusDays(15))
                .origemDados("Cadastro feito pela cooperativa")
                .dataAtualizacao(HOJE.minusDays(10))
                .itensVerificados("Pesagem presencial, horários de atendimento e tipo de PET aceito")
                .responsavelVerificacao("Supervisão Técnica Mandabaa")
                .canalContato("contato@mandabaa.com")
                .build();

        when(repositorioPontoColeta.findById(pontoId)).thenReturn(Optional.of(pontoVerificado));

        // WHEN: a consulta de verificação do ponto é realizada pelo identificador
        PontoColetaDTO resultado = servicoBuscaPontos.buscarPorId(pontoId);

        // THEN: as informações completas de auditoria e situação de verificação devem ser retornadas
        assertNotNull(resultado);
        assertEquals(pontoId, resultado.getId());
        assertEquals("Cooperativa Verde", resultado.getNome());
        assertTrue(resultado.getVerificado());
        assertNotNull(resultado.getDataVerificacao());
        assertEquals("Pesagem presencial, horários de atendimento e tipo de PET aceito", resultado.getItensVerificados());
        assertEquals("Supervisão Técnica Mandabaa", resultado.getResponsavelVerificacao());
        assertEquals("contato@mandabaa.com", resultado.getCanalContato());
        assertNotNull(resultado.getSignificadoVerificacao());
        assertTrue(resultado.getSignificadoVerificacao().contains("vistoria presencial"));
        assertFalse(resultado.getDadosDesatualizados());
        verify(repositorioPontoColeta).findById(pontoId);
    }

    @Test
    @DisplayName("US08 - Deve consultar ponto existente porém pendente ou não verificado")
    void deveConsultarSituacaoDePontoNaoVerificadoOuPendente() {
        // GIVEN: um ponto cadastrado pela comunidade sem vistoria presencial confirmada (verificado = false)
        Long pontoId = 2L;
        PontoColeta pontoNaoVerificado = PontoColeta.builder()
                .id(pontoId)
                .nome("Ecoponto Comunitário")
                .endereco("Praça Central, 20")
                .bairro("Vila Regina")
                .cidade("Rio Tinto")
                .verificado(false)
                .dataVerificacao(null)
                .dataAtualizacao(HOJE.minusDays(5))
                .origemDados("Levantamento comunitário")
                .canalContato("suporte@mandabaa.com")
                .build();

        when(repositorioPontoColeta.findById(pontoId)).thenReturn(Optional.of(pontoNaoVerificado));

        // WHEN: a consulta da situação do ponto é solicitada
        PontoColetaDTO resultado = servicoBuscaPontos.buscarPorId(pontoId);

        // THEN: deve indicar que o ponto não possui verificação confirmada e explicitar o significado
        assertNotNull(resultado);
        assertEquals(pontoId, resultado.getId());
        assertFalse(resultado.getVerificado());
        assertNull(resultado.getDataVerificacao());
        assertNotNull(resultado.getSignificadoVerificacao());
        assertTrue(resultado.getSignificadoVerificacao().contains("sem auditoria presencial"));
        assertEquals("Indisponível", resultado.getItensVerificados());
        verify(repositorioPontoColeta).findById(pontoId);
    }

    @Test
    @DisplayName("US08 - Deve lançar RecursoNaoEncontradoExcecao ao consultar ponto inexistente")
    void deveLancarExcecaoAoConsultarPontoInexistente() {
        // GIVEN: um identificador de ponto que não consta no banco de dados
        Long idInexistente = 999L;
        when(repositorioPontoColeta.findById(idInexistente)).thenReturn(Optional.empty());

        // WHEN & THEN: a consulta deve falhar lançando RecursoNaoEncontradoExcecao
        assertThrows(RecursoNaoEncontradoExcecao.class, () -> servicoBuscaPontos.buscarPorId(idInexistente));
        verify(repositorioPontoColeta).findById(idInexistente);
    }
}
