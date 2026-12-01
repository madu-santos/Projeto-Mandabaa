package com.mandabaa.carteira.servico;

import com.mandabaa.carteira.dto.ItemResgateDTO;
import com.mandabaa.carteira.entidade.Resgate;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.usuarios.entidade.Usuario;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Testes da Pessoa 4 (Sprint 6) — Comportamentos pendentes da US03:
 * atualização de situações de cupons (UTILIZADO / EXPIRADO) e cashback (PAGAMENTO_CONFIRMADO),
 * além da regra de conversão oficial de cashback (100 pontos = R$ 2,00).
 */
@ExtendWith(MockitoExtension.class)
class ServicoResgateSituacoesTest {

    @Mock
    private RepositorioUsuario repositorioUsuario;

    @Mock
    private RepositorioOferta repositorioOferta;

    @Mock
    private RepositorioResgate repositorioResgate;

    @InjectMocks
    private ServicoResgate servicoResgate;

    private Resgate criarCupomDisponivel(LocalDate validade) {
        Usuario usuario = Usuario.builder().id(1L).nome("Alex").saldoPontos(500).build();
        Oferta oferta = Oferta.builder()
                .id(20L)
                .titulo("Desconto 10%")
                .parceiro("Supermercado Verde")
                .tipo("CUPOM")
                .custoPontos(500)
                .estoque(10)
                .validade(validade)
                .ativa(true)
                .build();
        return Resgate.builder()
                .id(100L)
                .usuario(usuario)
                .oferta(oferta)
                .tipo("CUPOM")
                .situacao("DISPONIVEL")
                .codigoComprovante("CUPOM123")
                .pontosDescontados(500)
                .criadoEm(LocalDateTime.now())
                .build();
    }

    private Resgate criarCashbackPendente() {
        Usuario usuario = Usuario.builder().id(1L).nome("Alex").saldoPontos(500).build();
        Oferta oferta = Oferta.builder()
                .id(10L)
                .titulo("Cashback de R$ 5,00")
                .parceiro("Mandabaa Cashback")
                .tipo("CASHBACK")
                .valorCashback(new BigDecimal("5.00"))
                .custoPontos(250)
                .estoque(10)
                .validade(LocalDate.now().plusDays(30))
                .ativa(true)
                .build();
        return Resgate.builder()
                .id(200L)
                .usuario(usuario)
                .oferta(oferta)
                .tipo("CASHBACK")
                .situacao("PAGAMENTO_PENDENTE")
                .codigoComprovante("PIX123")
                .formaRecebimento("alex@mandabaa.com")
                .pontosDescontados(250)
                .criadoEm(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("US03 (Pessoa 4): Deve confirmar utilização de cupom DISPONIVEL -> UTILIZADO")
    void deveMarcarCupomDisponivelComoUtilizado() {
        Resgate resgate = criarCupomDisponivel(LocalDate.now().plusDays(5));
        when(repositorioResgate.findById(100L)).thenReturn(Optional.of(resgate));
        when(repositorioResgate.save(any(Resgate.class))).thenAnswer(i -> i.getArgument(0));

        ItemResgateDTO atualizado = servicoResgate.atualizarSituacao(100L, "UTILIZADO");

        assertEquals("UTILIZADO", atualizado.getSituacao());
        assertEquals("UTILIZADO", resgate.getSituacao());
        verify(repositorioResgate).save(resgate);
    }

    @Test
    @DisplayName("US03 (Pessoa 4): Deve expirar cupom quando oferta estiver vencida ao listar resgates")
    void deveExpirarCupomVencidoAutomaticamenteAoListar() {
        Resgate resgate = criarCupomDisponivel(LocalDate.now().minusDays(1));
        when(repositorioUsuario.existsById(1L)).thenReturn(true);
        when(repositorioResgate.findByUsuarioIdOrderByCriadoEmDesc(1L)).thenReturn(List.of(resgate));
        when(repositorioResgate.save(any(Resgate.class))).thenAnswer(i -> i.getArgument(0));

        List<ItemResgateDTO> itens = servicoResgate.listarResgatesDoUsuario(1L);

        assertEquals(1, itens.size());
        assertEquals("EXPIRADO", itens.get(0).getSituacao());
        verify(repositorioResgate).save(resgate);
    }

    @Test
    @DisplayName("US03 (Pessoa 4): Deve confirmar pagamento de cashback PAGAMENTO_PENDENTE -> PAGAMENTO_CONFIRMADO")
    void deveConfirmarPagamentoCashback() {
        Resgate resgate = criarCashbackPendente();
        when(repositorioResgate.findById(200L)).thenReturn(Optional.of(resgate));
        when(repositorioResgate.save(any(Resgate.class))).thenAnswer(i -> i.getArgument(0));

        ItemResgateDTO atualizado = servicoResgate.atualizarSituacao(200L, "PAGAMENTO_CONFIRMADO");

        assertEquals("PAGAMENTO_CONFIRMADO", atualizado.getSituacao());
        assertEquals("PAGAMENTO_CONFIRMADO", resgate.getSituacao());
        verify(repositorioResgate).save(resgate);
    }

    @Test
    @DisplayName("US03 (Pessoa 4): Não deve permitir confirmar pagamento em resgate do tipo CUPOM")
    void deveRecusarConfirmacaoPagamentoEmCupom() {
        Resgate cupom = criarCupomDisponivel(LocalDate.now().plusDays(5));
        when(repositorioResgate.findById(100L)).thenReturn(Optional.of(cupom));

        assertThrows(IllegalArgumentException.class,
                () -> servicoResgate.atualizarSituacao(100L, "PAGAMENTO_CONFIRMADO"));

        verify(repositorioResgate, never()).save(any());
    }

    @Test
    @DisplayName("US03 (Pessoa 4): Não deve permitir utilizar cupom já expirado")
    void deveRecusarUtilizacaoDeCupomExpirado() {
        Resgate cupom = criarCupomDisponivel(LocalDate.now().plusDays(5));
        cupom.setSituacao("EXPIRADO");
        when(repositorioResgate.findById(100L)).thenReturn(Optional.of(cupom));

        assertThrows(IllegalArgumentException.class,
                () -> servicoResgate.atualizarSituacao(100L, "UTILIZADO"));

        verify(repositorioResgate, never()).save(any());
    }

    @Test
    @DisplayName("US03 (Pessoa 4): Conversão oficial de pontos em cashback deve seguir 100 pontos = R$ 2,00 (R$ 0,02/ponto)")
    void deveCalcularConversaoOficialCashback() {
        assertEquals(new BigDecimal("5.00"), servicoResgate.calcularValorCashbackEmReais(250));
        assertEquals(new BigDecimal("2.00"), servicoResgate.calcularValorCashbackEmReais(100));
        assertEquals(new BigDecimal("16.00"), servicoResgate.calcularValorCashbackEmReais(800));
    }
}
