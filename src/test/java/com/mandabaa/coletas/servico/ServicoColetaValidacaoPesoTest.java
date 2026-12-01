package com.mandabaa.coletas.servico;

import com.mandabaa.coletas.repositorio.RepositorioColeta;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Testes da Pessoa 4 (Sprint 6) — Validação de peso não finito (NaN / Infinito).
 */
@ExtendWith(MockitoExtension.class)
class ServicoColetaValidacaoPesoTest {

    @Mock
    private RepositorioColeta repositorioColeta;

    @Mock
    private RepositorioUsuario repositorioUsuario;

    @InjectMocks
    private ServicoColeta servicoColeta;

    @Test
    @DisplayName("Pessoa 4: Peso NaN ou Infinito deve ser recusado com IllegalArgumentException")
    void deveRecusarPesoNaNEInfinito() {
        // WHEN / THEN: Double.NaN e Double.POSITIVE_INFINITY passavam por (pesoKg <= 0.0)
        assertThrows(IllegalArgumentException.class,
                () -> servicoColeta.registrarEntregaValidada(1L, "Cooperativa Verde", Double.NaN, 0));

        assertThrows(IllegalArgumentException.class,
                () -> servicoColeta.registrarEntregaValidada(1L, "Cooperativa Verde", Double.POSITIVE_INFINITY, 0));

        assertThrows(IllegalArgumentException.class,
                () -> servicoColeta.registrarEntregaValidada(1L, "Cooperativa Verde", Double.NEGATIVE_INFINITY, 0));

        verifyNoInteractions(repositorioColeta, repositorioUsuario);
    }
}
