package org.example.leitor;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Identifica a codificação provável de um CSV: BOM, UTF-8 válido ou Windows-1252
 * (padrão de arquivos gerados pelo Excel em português).
 */
public final class DetectorCodificacao {

    private DetectorCodificacao() {
    }

    public static Charset detectar(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xEF
                && (bytes[1] & 0xFF) == 0xBB
                && (bytes[2] & 0xFF) == 0xBF) {
            return StandardCharsets.UTF_8;
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xFE) {
            return StandardCharsets.UTF_16LE;
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE && (bytes[1] & 0xFF) == 0xFF) {
            return StandardCharsets.UTF_16BE;
        }
        if (ehUtf8Valido(bytes)) {
            return StandardCharsets.UTF_8;
        }
        return Charset.forName("windows-1252");
    }

    private static boolean ehUtf8Valido(byte[] bytes) {
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                    .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(bytes));
            return true;
        } catch (java.nio.charset.CharacterCodingException e) {
            return false;
        }
    }

    public static Charset porNome(String nome) {
        if (nome == null || nome.isBlank()) {
            return null;
        }
        try {
            return Charset.forName(nome.strip());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Codificação desconhecida: " + nome
                    + ". Exemplos válidos: UTF-8, ISO-8859-1, windows-1252.");
        }
    }

    public static String removerBom(String texto) {
        if (texto == null || texto.isEmpty()) {
            return texto == null ? "" : texto;
        }
        if (texto.charAt(0) == '\uFEFF') {
            return texto.substring(1);
        }
        return texto;
    }

    static final char[] DELIMITADORES = {';', ',', '\t', '|'};

    public static char detectarDelimitador(String texto) {
        int[] contagens = new int[DELIMITADORES.length];
        String[] linhas = texto.split("\\R", 12);
        int limite = Math.min(linhas.length, 10);
        boolean dentroDeAspas = false;
        for (int i = 0; i < limite; i++) {
            String linha = linhas[i];
            if (linha.isBlank()) {
                continue;
            }
            for (int j = 0; j < linha.length(); j++) {
                char c = linha.charAt(j);
                if (c == '"') {
                    if (dentroDeAspas && j + 1 < linha.length() && linha.charAt(j + 1) == '"') {
                        j++;
                    } else {
                        dentroDeAspas = !dentroDeAspas;
                    }
                } else if (!dentroDeAspas) {
                    for (int d = 0; d < DELIMITADORES.length; d++) {
                        if (DELIMITADORES[d] == c) {
                            contagens[d]++;
                            break;
                        }
                    }
                }
            }
        }

        int melhor = 0;
        for (int i = 1; i < contagens.length; i++) {
            if (contagens[i] > contagens[melhor]) {
                melhor = i;
            }
        }
        return contagens[melhor] == 0 ? ',' : DELIMITADORES[melhor];
    }
}
