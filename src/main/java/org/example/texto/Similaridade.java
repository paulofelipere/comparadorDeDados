package org.example.texto;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Cálculo de similaridade entre dois nomes já normalizados (sem acentos, maiúsculos).
 *
 * <p>São combinadas três métricas e utilizada a maior pontuação:</p>
 * <ul>
 *   <li>Jaro-Winkler: boa para erros de digitação e caracteres trocados;</li>
 *   <li>Levenshtein normalizada: boa para letras faltando/sobrando;</li>
 *   <li>Dice por palavras: boa quando um nome tem um sobrenome adicional.</li>
 * </ul>
 */
public final class Similaridade {

    private Similaridade() {
    }

    /**
     * Retorna um valor entre 0.0 (nomes totalmente diferentes) e 1.0 (idênticos).
     */
    public static double calcular(String a, String b) {
        if (a == null || b == null) {
            return 0.0;
        }
        if (a.equals(b)) {
            return 1.0;
        }
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        return Math.max(jaroWinkler(a, b), Math.max(levenshteinNormalizada(a, b), dicePorPalavras(a, b)));
    }

    /** Jaro-Winkler com escala de prefixo de 0,1 e até 4 caracteres de prefixo. */
    public static double jaroWinkler(String a, String b) {
        double jaro = jaro(a, b);
        int prefixo = 0;
        int limite = Math.min(4, Math.min(a.length(), b.length()));
        while (prefixo < limite && a.charAt(prefixo) == b.charAt(prefixo)) {
            prefixo++;
        }
        return jaro + prefixo * 0.1 * (1.0 - jaro);
    }

    static double jaro(String a, String b) {
        int tamanhoA = a.length();
        int tamanhoB = b.length();
        if (tamanhoA == 0 && tamanhoB == 0) {
            return 1.0;
        }
        if (tamanhoA == 0 || tamanhoB == 0) {
            return 0.0;
        }

        int distancia = Math.max(tamanhoA, tamanhoB) / 2 - 1;
        if (distancia < 0) {
            distancia = 0;
        }

        boolean[] casadosA = new boolean[tamanhoA];
        boolean[] casadosB = new boolean[tamanhoB];
        int casados = 0;

        for (int i = 0; i < tamanhoA; i++) {
            int inicio = Math.max(0, i - distancia);
            int fim = Math.min(i + distancia + 1, tamanhoB);
            for (int j = inicio; j < fim; j++) {
                if (!casadosB[j] && a.charAt(i) == b.charAt(j)) {
                    casadosA[i] = true;
                    casadosB[j] = true;
                    casados++;
                    break;
                }
            }
        }

        if (casados == 0) {
            return 0.0;
        }

        int transposicoes = 0;
        int j = 0;
        for (int i = 0; i < tamanhoA; i++) {
            if (casadosA[i]) {
                while (!casadosB[j]) {
                    j++;
                }
                if (a.charAt(i) != b.charAt(j)) {
                    transposicoes++;
                }
                j++;
            }
        }

        double t = transposicoes / 2.0;
        return ((double) casados / tamanhoA
                + (double) casados / tamanhoB
                + (casados - t) / casados) / 3.0;
    }

    /** Similaridade baseada em distância de edição: 1 - (distância / maior tamanho). */
    public static double levenshteinNormalizada(String a, String b) {
        int distancia = levenshtein(a, b);
        int maior = Math.max(a.length(), b.length());
        return maior == 0 ? 1.0 : 1.0 - ((double) distancia / maior);
    }

    static int levenshtein(String a, String b) {
        int[] anterior = new int[b.length() + 1];
        int[] atual = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            anterior[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            atual[0] = i;
            char caractereA = a.charAt(i - 1);
            for (int j = 1; j <= b.length(); j++) {
                int custo = caractereA == b.charAt(j - 1) ? 0 : 1;
                atual[j] = Math.min(Math.min(atual[j - 1] + 1, anterior[j] + 1), anterior[j - 1] + custo);
            }
            int[] troca = anterior;
            anterior = atual;
            atual = troca;
        }
        return anterior[b.length()];
    }

    /** Coeficiente de Dice sobre o conjunto de palavras dos dois nomes. */
    public static double dicePorPalavras(String a, String b) {
        Set<String> palavrasA = new HashSet<>(Arrays.asList(a.split(" ")));
        Set<String> palavrasB = new HashSet<>(Arrays.asList(b.split(" ")));
        palavrasA.remove("");
        palavrasB.remove("");
        if (palavrasA.isEmpty() || palavrasB.isEmpty()) {
            return 0.0;
        }
        int intersecao = 0;
        for (String palavra : palavrasA) {
            if (palavrasB.contains(palavra)) {
                intersecao++;
            }
        }
        return (2.0 * intersecao) / (palavrasA.size() + palavrasB.size());
    }
}
