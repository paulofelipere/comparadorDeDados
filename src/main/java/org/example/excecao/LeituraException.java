package org.example.excecao;

/**
 * Erro esperado durante a leitura/comparação, com mensagem amigável para o usuário.
 * Não representa falha de programação.
 */
public class LeituraException extends RuntimeException {

    public LeituraException(String mensagem) {
        super(mensagem);
    }

    public LeituraException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
