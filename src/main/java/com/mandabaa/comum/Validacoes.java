package com.mandabaa.comum;

import java.util.regex.Pattern;

/** Validações de texto usadas por mais de um módulo. */
public final class Validacoes {

    /** Tamanho das colunas de texto do banco. */
    public static final int TAMANHO_MAXIMO_TEXTO = 255;

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern CHAVE_ALEATORIA =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private Validacoes() {
    }

    public static void exigirTamanho(String texto, String campo) {
        if (texto != null && texto.length() > TAMANHO_MAXIMO_TEXTO) {
            throw new IllegalArgumentException(campo + " deve ter no máximo " + TAMANHO_MAXIMO_TEXTO + " caracteres.");
        }
    }

    public static boolean emailValido(String email) {
        return email != null && email.length() <= TAMANHO_MAXIMO_TEXTO && EMAIL.matcher(email.trim()).matches();
    }

    /** E-mail, chave aleatória, ou CPF, CNPJ e telefone (10 a 14 dígitos). Confere o formato, não a existência. */
    public static boolean chavePixValida(String chave) {
        String texto = chave.trim();
        if (emailValido(texto) || CHAVE_ALEATORIA.matcher(texto).matches()) {
            return true;
        }
        return texto.matches("^\\+?[0-9 ().\\-/]+$") && texto.replaceAll("[^0-9]", "").length() >= 10
                && texto.replaceAll("[^0-9]", "").length() <= 14;
    }
}
