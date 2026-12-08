package com.mandabaa.comum.excecao;

/** Login bloqueado temporariamente por excesso de senhas erradas. */
public class MuitasTentativasExcecao extends RuntimeException {

    public MuitasTentativasExcecao(String mensagem) {
        super(mensagem);
    }
}
