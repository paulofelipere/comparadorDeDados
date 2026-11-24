package org.example.texto;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normalização usada para comparar nomes.
 *
 * <p>A normalização remove acentos, ignora maiúsculas/minúsculas, troca pontuação
 * por espaço e elimina espaços repetidos. Assim, "José  da Silva" e "JOSE DA SILVA"
 * são considerados o mesmo nome.</p>
 */
public final class NormalizadorNome {

    private static final Pattern MARCAS_DE_ACENTO = Pattern.compile("\\p{M}+");
    private static final Pattern NAO_ALFANUMERICO = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern ESPACOS = Pattern.compile("\\s+");

    private NormalizadorNome() {
    }

    public static String normalizar(String valor) {
        if (valor == null) {
            return "";
        }
        String texto = valor.replace('\u00A0', ' ').strip();
        if (texto.isEmpty()) {
            return "";
        }
        texto = Normalizer.normalize(texto, Normalizer.Form.NFD);
        texto = MARCAS_DE_ACENTO.matcher(texto).replaceAll("");
        texto = NAO_ALFANUMERICO.matcher(texto).replaceAll(" ");
        texto = ESPACOS.matcher(texto).replaceAll(" ").strip();
        return texto.toUpperCase(Locale.ROOT);
    }

    /** Compara duas grafias considerando apenas espaços nas pontas. */
    public static boolean mesmaGrafia(String a, String b) {
        String esquerda = a == null ? "" : a.strip();
        String direita = b == null ? "" : b.strip();
        return esquerda.equals(direita);
    }
}
