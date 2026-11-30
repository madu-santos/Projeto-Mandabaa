package com.mandabaa.pontos.controlador;

import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.servico.ServicoBuscaPontos;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Map;

/**
 * Rotas da busca de pontos de coleta (US02). Não exigem login.
 * Os parâmetros são opcionais aqui para que o serviço devolva a mensagem de erro adequada.
 */
@RestController
@RequestMapping("/api/pontos")
@RequiredArgsConstructor
public class ControladorPontoColeta {

    private final ServicoBuscaPontos servicoBuscaPontos;

    @GetMapping("/proximos")
    public List<PontoColetaDTO> buscarProximos(@RequestParam(required = false) Double latitude,
                                               @RequestParam(required = false) Double longitude) {
        return servicoBuscaPontos.buscarProximos(latitude, longitude);
    }

    @GetMapping("/busca")
    public List<PontoColetaDTO> buscarPorLocalidade(@RequestParam(required = false) String termo) {
        return servicoBuscaPontos.buscarPorLocalidade(termo);
    }

    /** Consulta detalhes e situação de verificação de um ponto (US08). */
    @GetMapping("/{id}")
    public PontoColetaDTO buscarPorId(@PathVariable Long id) {
        return servicoBuscaPontos.buscarPorId(id);
    }

    /** Ex.: latitude=abc deve ser erro de quem chamou (400), e não erro interno (500). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> tratarParametroInvalido() {
        return ResponseEntity.badRequest().body(Map.of("status", "ERRO", "mensagem", "Localização inválida."));
    }
}
