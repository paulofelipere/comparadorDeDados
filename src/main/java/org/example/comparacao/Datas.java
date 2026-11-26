package org.example.comparacao;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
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

    private static final DateTimeFormatter FORMATO = DateTimeFormatter
            .ofPattern("dd/MM/yyyy")
            .withResolverStyle(ResolverStyle.STRICT);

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

    /** Devolve a data normalizada, ou um traço quando não há informação. */
    public static String ouTraco(String data) {
        String normalizada = normalizar(data);
        return normalizada.isEmpty() ? "—" : normalizada;
    }

    /** Devolve as datas formatadas, ou um traço quando não há informação. */
    public static String ouTraco(List<String> datas) {
        String texto = texto(datas);
        return texto.isEmpty() ? "—" : texto;
    }

    /**
     * Normaliza datas equivalentes para {@code dd/MM/yyyy}. Aceita os formatos
     * usados pelos relatórios ({@code dd/MM/yyyy}) e pelo TOTVS ({@code M/d/yy}).
     * Datas não reconhecidas são mantidas como texto.
     */
    public static String normalizar(String data) {
        if (data == null) {
            return "";
        }
        String limpo = data.strip();
        if (limpo.isEmpty()) {
            return "";
        }
        LocalDate interpretada = interpretar(limpo);
        return interpretada == null ? limpo : FORMATO.format(interpretada);
    }

    static LocalDate interpretar(String texto) {
        if (texto == null) {
            return null;
        }
        String limpo = texto.strip();
        String[] partes = limpo.split("/");
        if (partes.length != 3) {
            return null;
        }
        try {
            int primeiro = Integer.parseInt(partes[0].strip());
            int segundo = Integer.parseInt(partes[1].strip());
            int ano = Integer.parseInt(partes[2].strip());
            boolean anoCurto = partes[2].strip().length() <= 2;
            if (ano < 100) {
                ano += 2000;
            }

            int dia;
            int mes;
            if (primeiro > 12) {
                dia = primeiro;
                mes = segundo;
            } else if (segundo > 12) {
                mes = primeiro;
                dia = segundo;
            } else if (anoCurto) {
                mes = primeiro;
                dia = segundo;
            } else {
                dia = primeiro;
                mes = segundo;
            }
            return LocalDate.of(ano, mes, dia);
        } catch (NumberFormatException | DateTimeException e) {
            return null;
        }
    }

    private static List<String> unicas(List<String> datas) {
        if (datas == null || datas.isEmpty()) {
            return List.of();
        }
        Set<String> vistas = new LinkedHashSet<>();
        List<String> resultado = new ArrayList<>();
        for (String data : datas) {
            String normalizada = normalizar(data);
            if (!normalizada.isEmpty() && vistas.add(normalizada)) {
                resultado.add(normalizada);
            }
        }
        return resultado;
    }
}
