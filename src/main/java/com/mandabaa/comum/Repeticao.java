package com.mandabaa.comum;

import org.springframework.dao.OptimisticLockingFailureException;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Quando duas operações disputam o mesmo registro, a que perdeu é refeita do começo,
 * já enxergando os dados atualizados. Chame de fora da transação (no controlador).
 */
public final class Repeticao {

    private static final int TENTATIVAS = 30;
    private static final int ESPERA_MAXIMA_MS = 100;

    private Repeticao() {
    }

    public static <T> T emCasoDeConflito(Supplier<T> operacao) {
        for (int tentativa = 1; ; tentativa++) {
            try {
                return operacao.get();
            } catch (OptimisticLockingFailureException conflito) {
                if (tentativa >= TENTATIVAS) {
                    throw conflito;
                }
                esperar(Math.min(ESPERA_MAXIMA_MS, tentativa * 10));
            }
        }
    }

    /** Espera um tempo sorteado para os concorrentes não colidirem de novo. */
    private static void esperar(int limiteMs) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(1, limiteMs + 1));
        } catch (InterruptedException interrompido) {
            Thread.currentThread().interrupt();
        }
    }
}
