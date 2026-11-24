package org.example.modelo;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/**
 * Tipo de arquivo aceito na comparação.
 */
public enum TipoArquivo {

    CSV("CSV"),
    XLSX("XLSX");

    private final String rotulo;

    TipoArquivo(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Identifica o tipo pela extensão do arquivo (.csv, .xlsx ou .xls). */
    public static Optional<TipoArquivo> detectar(Path arquivo) {
        if (arquivo == null || arquivo.getFileName() == null) {
            return Optional.empty();
        }
        String nome = arquivo.getFileName().toString().toLowerCase(Locale.ROOT);
        if (nome.endsWith(".csv")) {
            return Optional.of(CSV);
        }
        if (nome.endsWith(".xlsx") || nome.endsWith(".xls")) {
            return Optional.of(XLSX);
        }
        return Optional.empty();
    }

    public static TipoArquivo porNome(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Informe o tipo do arquivo: csv ou xlsx.");
        }
        return switch (valor.strip().toLowerCase(Locale.ROOT)) {
            case "csv", "texto" -> CSV;
            case "xlsx", "xls", "excel", "planilha" -> XLSX;
            default -> throw new IllegalArgumentException(
                    "Tipo de arquivo desconhecido: " + valor + ". Use csv ou xlsx.");
        };
    }
}
