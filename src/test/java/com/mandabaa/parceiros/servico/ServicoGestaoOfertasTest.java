package com.mandabaa.parceiros.servico;

import com.mandabaa.carteira.entidade.Resgate;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.parceiros.dto.OfertaCadastroDTO;
import com.mandabaa.parceiros.entidade.EmpresaParceira;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.parceiros.repositorio.RepositorioEmpresaParceira;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicoGestaoOfertasTest {

    @Mock
    RepositorioEmpresaParceira empresas;

    @Mock
    RepositorioOferta ofertas;

    @Mock
    RepositorioResgate resgates;

    @InjectMocks
    ServicoGestaoOfertas servico;

    private OfertaCadastroDTO ofertaValida(String tipo) {
        OfertaCadastroDTO dto = new OfertaCadastroDTO();

        dto.setTitulo("Desconto sustentável");
        dto.setDescricao("Desconto em produtos selecionados");
        dto.setTipo(tipo);
        dto.setCustoPontos(200);
        dto.setEstoque(20);
        dto.setValidade(LocalDate.now().plusDays(30));
        dto.setCondicoes("Válido uma vez por CPF");

        return dto;
    }

    @Test
    void deveCadastrarOfertaVinculadaAEmpresa() {
        EmpresaParceira empresa = EmpresaParceira.builder()
                .id(7L)
                .nome("Mercado Verde")
                .email("contato@verde.com")
                .build();

        when(empresas.findById(7L))
                .thenReturn(Optional.of(empresa));

        when(ofertas.save(any(Oferta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Oferta salva = servico.cadastrarOferta(
                7L, ofertaValida("DESCONTO")
        );

        assertEquals(empresa, salva.getEmpresa());
        assertEquals("Mercado Verde", salva.getParceiro());
        assertEquals("CUPOM", salva.getTipo());

        verify(ofertas).save(any(Oferta.class));
    }

    @Test
    void deveRejeitarCashbackSemValorOuPercentual() {
        when(empresas.findById(7L))
                .thenReturn(Optional.of(
                        EmpresaParceira.builder()
                                .id(7L)
                                .nome("Empresa")
                                .build()
                ));

        OfertaCadastroDTO dto = ofertaValida("CASHBACK");

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> servico.cadastrarOferta(7L, dto)
        );

        assertTrue(
                erro.getMessage().contains("valor em reais ou o percentual")
        );

        verify(ofertas, never()).save(any());
    }

    @Test
    void deveAceitarCashbackPorPercentual() {
        when(empresas.findById(7L))
                .thenReturn(Optional.of(
                        EmpresaParceira.builder()
                                .id(7L)
                                .nome("Empresa")
                                .build()
                ));

        when(ofertas.save(any(Oferta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        OfertaCadastroDTO dto = ofertaValida("CASHBACK");

        dto.setPercentualCashback(
                new BigDecimal("5.00")
        );

        Oferta salva = servico.cadastrarOferta(7L, dto);

        assertEquals(
                new BigDecimal("5.00"),
                salva.getPercentualCashback()
        );
    }

    @Test
    void naoDevePermitirEditarOfertaDeOutraEmpresa() {
        when(empresas.findById(8L))
                .thenReturn(Optional.of(
                        EmpresaParceira.builder()
                                .id(8L)
                                .nome("Outra")
                                .build()
                ));

        when(ofertas.findByIdAndEmpresaId(10L, 8L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> servico.atualizarOferta(
                        8L, 10L, ofertaValida("DESCONTO")
                )
        );

        verify(ofertas, never()).save(any());
    }

    @Test
    void deveRegistrarUtilizacaoDeCupom() {
        Oferta oferta = Oferta.builder()
                .id(10L)
                .build();

        Resgate resgate = Resgate.builder()
                .id(5L)
                .oferta(oferta)
                .tipo("CUPOM")
                .situacao("DISPONIVEL")
                .build();

        when(empresas.findById(7L))
                .thenReturn(Optional.of(
                        EmpresaParceira.builder()
                                .id(7L)
                                .build()
                ));

        when(ofertas.findByIdAndEmpresaId(10L, 7L))
                .thenReturn(Optional.of(oferta));

        when(resgates.findByIdAndOfertaId(5L, 10L))
                .thenReturn(Optional.of(resgate));

        when(resgates.save(any(Resgate.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        assertEquals(
                "UTILIZADO",
                servico.registrarUtilizacao(7L, 10L, 5L).getSituacao()
        );
    }
}
