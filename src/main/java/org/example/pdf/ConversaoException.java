package org.example.pdf;

/**
 * Erro durante a conversão de PDF para XLSX, com mensagem amigável.
 */
public class ConversaoException extends RuntimeException {

    public ConversaoException(String mensagem) {
        super(mensagem);
    }

    public ConversaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
