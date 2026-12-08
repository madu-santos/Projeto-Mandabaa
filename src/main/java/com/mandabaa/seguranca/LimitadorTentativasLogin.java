package com.mandabaa.seguranca;

import com.mandabaa.comum.excecao.MuitasTentativasExcecao;
import com.mandabaa.comum.excecao.RecursoNaoEncontradoExcecao;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Bloqueia um login por um tempo depois de várias senhas erradas seguidas. Guardado em memória. */
public class LimitadorTentativasLogin {

    private static final int FALHAS_PERMITIDAS = 5;
    private static final Duration BLOQUEIO = Duration.ofMinutes(1);

    private record Falhas(int quantidade, Instant ultima) { }

    private final Map<String, Falhas> falhasPorLogin = new ConcurrentHashMap<>();

    public <T> T proteger(String login, Supplier<T> autenticacao) {
        String chave = normalizar(login);
        Falhas falhas = falhasPorLogin.get(chave);
        if (falhas != null && falhas.ultima().plus(BLOQUEIO).isBefore(Instant.now())) {
            falhasPorLogin.remove(chave);
            falhas = null;
        }
        if (falhas != null && falhas.quantidade() >= FALHAS_PERMITIDAS) {
            throw new MuitasTentativasExcecao("Muitas tentativas de login. Aguarde um minuto e tente novamente.");
        }
        try {
            T resposta = autenticacao.get();
            falhasPorLogin.remove(chave);
            return resposta;
        } catch (IllegalArgumentException | RecursoNaoEncontradoExcecao erro) {
            if (!chave.isEmpty()) {
                falhasPorLogin.merge(chave, new Falhas(1, Instant.now()),
                        (antes, nova) -> new Falhas(antes.quantidade() + 1, nova.ultima()));
            }
            throw erro;
        }
    }

    /** CPF e CNPJ contam igual com ou sem pontuação. */
    private String normalizar(String login) {
        if (login == null) {
            return "";
        }
        String texto = login.trim().toLowerCase();
        return texto.contains("@") ? texto : texto.replaceAll("[./\\- ]", "");
    }
}
