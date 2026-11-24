package org.example.gui;

import org.example.texto.NormalizadorNome;

import java.util.List;

/**
 * Regras de correspondência usadas pela busca/filtro das abas de resultado.
 *
 * <p>A comparação ignora acentos, maiúsculas/minúsculas e pontuação, então
 * {@code torax} encontra {@code TÓRAX} e {@code ana pau} encontra
 * {@code Ana Paula}.</p>
 */
public final class FiltroTabela {

    private FiltroTabela() {
    }

    /** Indica se o valor contém o texto do filtro (ou se o filtro está vazio). */
    public static boolean corresponde(String valor, String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return true;
        }
        String busca = NormalizadorNome.normalizar(filtro);
        if (busca.isEmpty()) {
            return true;
        }
        return NormalizadorNome.normalizar(valor).contains(busca);
    }

    /** Indica se algum dos valores contém o texto do filtro. */
    public static boolean corresponde(List<String> valores, String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return true;
        }
        for (String valor : valores) {
            if (corresponde(valor, filtro)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Critério de uma caixa de pesquisa. {@code coluna} é o índice da coluna
     * (0-based) ou -1 para pesquisar em todas.
     */
    public record Criterio(int coluna, String texto) {

        public Criterio {
            texto = texto == null ? "" : texto;
        }

        public boolean ativo() {
            return !texto.isBlank();
        }
    }

    /**
     * Aplica todos os critérios com lógica E: a linha só aparece quando atende
     * a todas as caixas de pesquisa ativas.
     */
    public static boolean corresponde(List<String> valores, List<Criterio> criterios) {
        if (criterios == null || criterios.isEmpty()) {
            return true;
        }
        for (Criterio criterio : criterios) {
            if (!criterio.ativo()) {
                continue;
            }
            if (criterio.coluna() >= 0) {
                if (criterio.coluna() >= valores.size()
                        || !corresponde(valores.get(criterio.coluna()), criterio.texto())) {
                    return false;
                }
            } else {
                boolean encontrou = false;
                for (String valor : valores) {
                    if (corresponde(valor, criterio.texto())) {
                        encontrou = true;
                        break;
                    }
                }
                if (!encontrou) {
                    return false;
                }
            }
        }
        return true;
    }
}
