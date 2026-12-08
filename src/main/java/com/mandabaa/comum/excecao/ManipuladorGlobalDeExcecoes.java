package com.mandabaa.comum.excecao;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;

/**
 * Captura as exceções de negócio e segurança em UM lugar só e devolve sempre o mesmo formato JSON:
 * {"status": "ERRO", "mensagem": "..."}.
 */
@Slf4j
@RestControllerAdvice
public class ManipuladorGlobalDeExcecoes {

    private static final String STATUS_ERRO = "ERRO";
    private static final String CHAVE_STATUS = "status";
    private static final String CHAVE_MENSAGEM = "mensagem";

    @ExceptionHandler(SaldoInsuficienteExcecao.class)
    public ResponseEntity<Map<String, Object>> tratarSaldoInsuficiente(SaldoInsuficienteExcecao excecao) {
        return respostaDeErro(HttpStatus.BAD_REQUEST, excecao.getMessage());
    }

    @ExceptionHandler(OfertaIndisponivelExcecao.class)
    public ResponseEntity<Map<String, Object>> tratarOfertaIndisponivel(OfertaIndisponivelExcecao excecao) {
        return respostaDeErro(HttpStatus.BAD_REQUEST, excecao.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> tratarDadosInvalidos(IllegalArgumentException excecao) {
        return respostaDeErro(HttpStatus.BAD_REQUEST, excecao.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> tratarValidacaoCampos(MethodArgumentNotValidException excecao) {
        String mensagem = excecao.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(erro -> erro.getDefaultMessage() != null ? erro.getDefaultMessage() : "Dados inválidos.")
                .orElse("Dados informados inválidos.");
        return respostaDeErro(HttpStatus.BAD_REQUEST, mensagem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> tratarCorpoIlegivel(HttpMessageNotReadableException excecao) {
        return respostaDeErro(HttpStatus.BAD_REQUEST, "Formato de dados inválido na requisição.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> tratarTipoParametroInvalido(MethodArgumentTypeMismatchException excecao) {
        return respostaDeErro(HttpStatus.BAD_REQUEST, "Parâmetro inválido: verifique o tipo dos dados informados.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> tratarParametroObrigatorioAusente(MissingServletRequestParameterException excecao) {
        return respostaDeErro(HttpStatus.BAD_REQUEST, "Parâmetro obrigatório não informado: " + excecao.getParameterName());
    }

    @ExceptionHandler(RecursoNaoEncontradoExcecao.class)
    public ResponseEntity<Map<String, Object>> tratarNaoEncontrado(RecursoNaoEncontradoExcecao excecao) {
        return respostaDeErro(HttpStatus.NOT_FOUND, excecao.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> tratarNaoAutenticado(AuthenticationException excecao) {
        return respostaDeErro(HttpStatus.UNAUTHORIZED, "Acesso não autorizado. Faça login para continuar.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> tratarAcessoNegado(AccessDeniedException excecao) {
        return respostaDeErro(HttpStatus.FORBIDDEN, "Acesso negado. Seu perfil não tem permissão para acessar este recurso.");
    }

    @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> tratarOperacaoSimultanea(Exception excecao) {
        return respostaDeErro(HttpStatus.CONFLICT,
                "Outra operação alterou estes dados ao mesmo tempo. Confira e tente novamente.");
    }

    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> tratarDadosEmConflito(Exception excecao) {
        log.warn("Gravação recusada pelo banco", excecao);
        return respostaDeErro(HttpStatus.CONFLICT, "Já existe um registro com estes dados.");
    }

    @ExceptionHandler(MuitasTentativasExcecao.class)
    public ResponseEntity<Map<String, Object>> tratarMuitasTentativas(MuitasTentativasExcecao excecao) {
        return respostaDeErro(HttpStatus.TOO_MANY_REQUESTS, excecao.getMessage());
    }

    /** Arquivo inexistente é 404, e não erro interno. */
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ResponseEntity<Void> tratarArquivoInexistente() {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> tratarErroInesperado(Exception excecao) {
        log.error("Erro inesperado no servidor", excecao);
        return respostaDeErro(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno. Tente novamente em instantes.");
    }

    private ResponseEntity<Map<String, Object>> respostaDeErro(HttpStatus statusHttp, String mensagem) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put(CHAVE_STATUS, STATUS_ERRO);
        corpo.put(CHAVE_MENSAGEM, mensagem);
        return ResponseEntity.status(statusHttp).body(corpo);
    }
}
