package org.example.comparacao;

import org.example.texto.NormalizadorNome;

/**
 * Regras de equivalência entre convênios usadas na comparação.
 */
public final class Convenios {

    private Convenios() {
    }

    /**
     * Devolve a chave normalizada do convênio.
     * {@code SUS CONTRATO} é tratado como equivalente a {@code SUS}.
     */
    public static String canonico(String convenio) {
        String chave = NormalizadorNome.normalizar(convenio);
        return "SUS CONTRATO".equals(chave) ? "SUS" : chave;
    }
}
