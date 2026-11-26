package org.example.comparacao;

import org.example.texto.NormalizadorNome;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Um nome que aparece nos dois arquivos, com os exames, convênios e datas
 * associados a cada lado.
 * {@code grafiaDiferente} indica que os textos originais do nome não são idênticos;
 * {@code dadosDiferentes} indica que os conjuntos de exames ou de convênios não coincidem.
 */
public record NomeIgual(
        String normalizado,
        String nome1,
        int linha1,
        String nome2,
        int linha2,
        List<String> exames1,
        List<String> convenios1,
        List<String> exames2,
        List<String> convenios2,
        List<String> datas1,
        List<String> datas2) {

    public NomeIgual {
        exames1 = List.copyOf(exames1);
        convenios1 = List.copyOf(convenios1);
        exames2 = List.copyOf(exames2);
        convenios2 = List.copyOf(convenios2);
        datas1 = List.copyOf(datas1);
        datas2 = List.copyOf(datas2);
    }

    public NomeIgual(String normalizado, String nome1, int linha1, String nome2, int linha2,
                     List<String> exames1, List<String> convenios1,
                     List<String> exames2, List<String> convenios2) {
        this(normalizado, nome1, linha1, nome2, linha2, exames1, convenios1, exames2, convenios2,
                List.of(), List.of());
    }

    public NomeIgual(String normalizado, String nome1, int linha1, String nome2, int linha2) {
        this(normalizado, nome1, linha1, nome2, linha2,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public boolean grafiaDiferente() {
        String esquerda = nome1 == null ? "" : nome1.strip();
        String direita = nome2 == null ? "" : nome2.strip();
        return !esquerda.equals(direita);
    }

    public boolean dadosDiferentes() {
        return dadosDiferentes(true, true);
    }

    public boolean dadosDiferentes(boolean compararExames, boolean compararConvenios) {
        return examesDiferentes(compararExames) || conveniosDiferentes(compararConvenios);
    }

    /** Indica que o conjunto de exames de um lado não coincide com o do outro. */
    public boolean examesDiferentes() {
        return examesDiferentes(true);
    }

    public boolean examesDiferentes(boolean comparar) {
        return comparar && !chaves(exames1).equals(chaves(exames2));
    }

    /** Indica que o conjunto de convênios de um lado não coincide com o do outro. */
    public boolean conveniosDiferentes() {
        return conveniosDiferentes(true);
    }

    public boolean conveniosDiferentes(boolean comparar) {
        return comparar && !chavesConvenios(convenios1).equals(chavesConvenios(convenios2));
    }

    public String exames1Texto() {
        return String.join("; ", exames1);
    }

    public String convenios1Texto() {
        return String.join("; ", convenios1);
    }

    public String exames2Texto() {
        return String.join("; ", exames2);
    }

    public String convenios2Texto() {
        return String.join("; ", convenios2);
    }

    private static Set<String> chaves(List<String> valores) {
        Set<String> conjunto = new LinkedHashSet<>();
        for (String valor : valores) {
            String chave = NormalizadorNome.normalizar(valor);
            if (!chave.isEmpty()) {
                conjunto.add(chave);
            }
        }
        return conjunto;
    }

    private static Set<String> chavesConvenios(List<String> valores) {
        Set<String> conjunto = new LinkedHashSet<>();
        for (String valor : valores) {
            String chave = Convenios.canonico(valor);
            if (!chave.isEmpty()) {
                conjunto.add(chave);
            }
        }
        return conjunto;
    }
}
