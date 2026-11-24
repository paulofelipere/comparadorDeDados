package org.example.comparacao;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Formata as datas para exibição nos resultados.
 *
 * <p>Datas repetidas são mostradas uma única vez. Quando os dois arquivos têm
 * datas diferentes para o mesmo nome/exame, as duas listas aparecem separadas
 * por {@code " / "}.</p>
 */
public final class Datas {

    private Datas() {
    }

    /** Lista as datas sem repetição, separadas por ponto e vírgula. */
    public static String texto(List<String> datas) {
        List<String> unicas = unicas(datas);
        return unicas.isEmpty() ? "" : String.join("; ", unicas);
    }

    /**
     * Mostra as datas dos dois lados. Se forem iguais, aparecem uma vez; se forem
     * diferentes, aparecem como {@code "datas do arquivo 1 / datas do arquivo 2"}.
     */
    public static String comparacao(List<String> datas1, List<String> datas2) {
        List<String> primeiro = unicas(datas1);
        List<String> segundo = unicas(datas2);
        if (primeiro.isEmpty() && segundo.isEmpty()) {
            return "";
        }
        if (segundo.isEmpty()) {
            return String.join("; ", primeiro);
        }
        if (primeiro.isEmpty()) {
            return String.join("; ", segundo);
        }
        if (new LinkedHashSet<>(primeiro).equals(new LinkedHashSet<>(segundo))) {
            return String.join("; ", primeiro);
        }
        return String.join("; ", primeiro) + " / " + String.join("; ", segundo);
    }

    /** Devolve a data, ou um traço quando não há informação. */
    public static String ouTraco(String data) {
        return data == null || data.isBlank() ? "—" : data.strip();
    }

    /** Devolve as datas formatadas, ou um traço quando não há informação. */
    public static String ouTraco(List<String> datas) {
        String texto = texto(datas);
        return texto.isEmpty() ? "—" : texto;
    }

    private static List<String> unicas(List<String> datas) {
        if (datas == null || datas.isEmpty()) {
            return List.of();
        }
        Set<String> vistas = new LinkedHashSet<>();
        List<String> resultado = new ArrayList<>();
        for (String data : datas) {
            if (data == null || data.isBlank()) {
                continue;
            }
            String limpa = data.strip();
            if (vistas.add(limpa)) {
                resultado.add(limpa);
            }
        }
        return resultado;
    }
}
