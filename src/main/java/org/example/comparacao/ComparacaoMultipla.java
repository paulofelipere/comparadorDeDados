package org.example.comparacao;

import org.example.modelo.FonteNomes;

import java.util.List;

/**
 * Resultado de uma comparação que pode envolver vários pares de abas/arquivos.
 *
 * @param resultados um resultado por comparação (par de abas ou par de arquivos)
 * @param avisos     abas ignoradas ou sem par, para informação do usuário
 * @param rotulos    rótulos personalizados para cada resultado; quando vazio, são gerados
 *                   a partir das abas/origens
 */
public record ComparacaoMultipla(
        List<ResultadoComparacao> resultados,
        List<String> avisos,
        List<String> rotulos) {

    public ComparacaoMultipla {
        resultados = List.copyOf(resultados);
        avisos = List.copyOf(avisos);
        rotulos = List.copyOf(rotulos);
        if (!rotulos.isEmpty() && rotulos.size() != resultados.size()) {
            throw new IllegalArgumentException("A quantidade de rótulos deve ser igual à de resultados.");
        }
    }

    public ComparacaoMultipla(List<ResultadoComparacao> resultados, List<String> avisos) {
        this(resultados, avisos, List.of());
    }

    public boolean temDiferencas() {
        return resultados.stream().anyMatch(ResultadoComparacao::temDiferencas);
    }

    public int comparacoesComDiferencas() {
        return (int) resultados.stream().filter(ResultadoComparacao::temDiferencas).count();
    }

    public boolean unica() {
        return resultados.size() == 1;
    }

    public String rotulo(int indice) {
        if (rotulos.size() == resultados.size()) {
            return rotulos.get(indice);
        }
        return rotulo(resultados.get(indice));
    }

    public static String rotulo(ResultadoComparacao resultado) {
        return rotuloAba(resultado.origem1()) + " x " + rotuloAba(resultado.origem2());
    }

    private static String rotuloAba(FonteNomes fonte) {
        return fonte.rotuloOrigem();
    }
}
