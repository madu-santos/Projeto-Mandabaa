package com.mandabaa.pontos.servico;

import com.mandabaa.comum.excecao.RecursoNaoEncontradoExcecao;
import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.entidade.PontoColeta;
import com.mandabaa.pontos.repositorio.RepositorioPontoColeta;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Busca de pontos de coleta por proximidade ou por bairro, cidade ou CEP (US02). */
@Service
@RequiredArgsConstructor
public class ServicoBuscaPontos {

    public static final double RAIO_DE_BUSCA_KM = 10.0;
    private static final int TAMANHO_MINIMO_DO_TERMO = 2;
    private static final int DIGITOS_MINIMOS_DO_CEP = 5;
    private static final String MENSAGEM_ID_OBRIGATORIO = "Identificador do ponto é obrigatório.";
    private static final String MENSAGEM_PONTO_NAO_ENCONTRADO = "Ponto de coleta não encontrado com o ID informado: ";

    private final RepositorioPontoColeta repositorioPontoColeta;
    private final Clock relogio;

    /** Pontos num raio de 10 km, do mais próximo para o mais distante. */
    @Transactional(readOnly = true)
    public List<PontoColetaDTO> buscarProximos(Double latitude, Double longitude) {
        validarCoordenadas(latitude, longitude);
        LocalDateTime agora = LocalDateTime.now(relogio);

        return repositorioPontoColeta.findAll().stream()
                .filter(ponto -> ponto.getLatitude() != null && ponto.getLongitude() != null)
                .map(ponto -> new PontoComDistancia(ponto, CalculadoraDistancia.emQuilometros(
                        latitude, longitude, ponto.getLatitude(), ponto.getLongitude())))
                .filter(item -> item.quilometros() <= RAIO_DE_BUSCA_KM)
                .sorted(Comparator.comparingDouble(PontoComDistancia::quilometros))
                .map(item -> converterComDistancia(item, agora))
                .toList();
    }

    /** Busca manual, usada quando a localização está desativada ou foi negada. */
    @Transactional(readOnly = true)
    public List<PontoColetaDTO> buscarPorLocalidade(String termo) {
        String termoLimpo = validarTermo(termo);
        LocalDateTime agora = LocalDateTime.now(relogio);

        return repositorioPontoColeta.findAll().stream()
                .filter(ponto -> correspondeAoTermo(ponto, termoLimpo))
                .sorted(Comparator.comparing(PontoColeta::getNome))
                .map(ponto -> ConversorPontoColeta.converter(ponto, agora))
                .toList();
    }

    /** Consulta os detalhes e a situação de verificação de um ponto específico (US08). */
    @Transactional(readOnly = true)
    public PontoColetaDTO buscarPorId(Long id) {
        validarId(id);
        LocalDateTime agora = LocalDateTime.now(relogio);
        return repositorioPontoColeta.findById(id)
                .map(ponto -> ConversorPontoColeta.converter(ponto, agora))
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao(MENSAGEM_PONTO_NAO_ENCONTRADO + id));
    }

    private void validarId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException(MENSAGEM_ID_OBRIGATORIO);
        }
    }

    private void validarCoordenadas(Double latitude, Double longitude) {
        // Double.isFinite recusa NaN e Infinito: comparações com NaN são sempre falsas.
        if (latitude == null || longitude == null
                || !Double.isFinite(latitude) || !Double.isFinite(longitude)
                || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
            throw new IllegalArgumentException("Localização inválida.");
        }
    }

    private String validarTermo(String termo) {
        if (termo == null || termo.trim().length() < TAMANHO_MINIMO_DO_TERMO) {
            throw new IllegalArgumentException("Informe um bairro, cidade ou CEP com pelo menos 2 caracteres.");
        }
        return termo.trim();
    }

    private boolean correspondeAoTermo(PontoColeta ponto, String termo) {
        if (pareceCep(termo)) {
            return somenteDigitos(ponto.getCep()).startsWith(somenteDigitos(termo));
        }
        String procurado = normalizar(termo);
        return normalizar(ponto.getBairro()).contains(procurado) || normalizar(ponto.getCidade()).contains(procurado);
    }

    private boolean pareceCep(String termo) {
        return termo.matches("[0-9\\- .]+") && somenteDigitos(termo).length() >= DIGITOS_MINIMOS_DO_CEP;
    }

    private String somenteDigitos(String texto) {
        return texto == null ? "" : texto.replaceAll("[^0-9]", "");
    }

    /** Remove acentos e ignora maiúsculas. */
    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private PontoColetaDTO converterComDistancia(PontoComDistancia item, LocalDateTime agora) {
        PontoColetaDTO dto = ConversorPontoColeta.converter(item.ponto(), agora);
        dto.setDistanciaKm(Math.round(item.quilometros() * 10) / 10.0);
        return dto;
    }

    private record PontoComDistancia(PontoColeta ponto, double quilometros) {
    }
}
