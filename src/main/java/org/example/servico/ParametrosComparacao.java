package org.example.servico;

import org.example.modelo.TipoArquivo;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Parâmetros de uma comparação, usados tanto pela linha de comando quanto pela interface gráfica.
 *
 * <p>Os dois arquivos podem ser de qualquer combinação de tipos: CSV+CSV, XLSX+XLSX ou CSV+XLSX.</p>
 */
public record ParametrosComparacao(
        Path arquivo1,
        TipoArquivo tipo1,
        Path arquivo2,
        TipoArquivo tipo2,
        String coluna1,
        String coluna2,
        String aba1,
        String aba2,
        Character delimitador,
        Charset codificacao,
        boolean semCabecalho1,
        boolean semCabecalho2,
        boolean todasAbas,
        double limiar,
        boolean usarSimilaridade) {

    public ParametrosComparacao {
        Objects.requireNonNull(arquivo1, "O primeiro arquivo é obrigatório.");
        Objects.requireNonNull(arquivo2, "O segundo arquivo é obrigatório.");
        Objects.requireNonNull(tipo1, "O tipo do primeiro arquivo é obrigatório.");
        Objects.requireNonNull(tipo2, "O tipo do segundo arquivo é obrigatório.");
        if (limiar <= 0.0 || limiar > 1.0) {
            throw new IllegalArgumentException("O limiar de similaridade deve estar entre 0 e 1.");
        }
    }
}
