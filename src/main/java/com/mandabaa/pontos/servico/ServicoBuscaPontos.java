package com.mandabaa.pontos.servico;

import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.repositorio.RepositorioPontoColeta;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;

/**
 * Busca de pontos de coleta (US02).
 * ESTADO ATUAL = ESQUELETO da fase RED do TDD: ainda sem regra de negócio.
 */
@Service
@RequiredArgsConstructor
public class ServicoBuscaPontos {

    private final RepositorioPontoColeta repositorioPontoColeta;
    private final Clock relogio;

    public List<PontoColetaDTO> buscarProximos(Double latitude, Double longitude) {
        return null; // fase RED
    }

    public List<PontoColetaDTO> buscarPorLocalidade(String termo) {
        return null; // fase RED
    }
}
