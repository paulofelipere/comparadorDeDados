package org.example.leitor;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.example.excecao.LeituraException;
import org.example.modelo.LinhaTabela;
import org.example.modelo.Tabela;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lê um arquivo CSV com detecção automática de codificação e delimitador.
 */
public final class LeitorCsv {

    private LeitorCsv() {
    }

    public static Tabela ler(Path arquivo, Character delimitadorInformado, Charset codificacaoInformada) {
        if (!Files.isRegularFile(arquivo)) {
            throw new LeituraException("Arquivo CSV não encontrado: " + arquivo.toAbsolutePath());
        }

        byte[] bytes;
        try {
            bytes = Files.readAllBytes(arquivo);
        } catch (IOException e) {
            throw new LeituraException("Não foi possível ler o CSV '" + arquivo + "': " + e.getMessage(), e);
        }

        if (bytes.length == 0) {
            throw new LeituraException("O CSV está vazio: " + arquivo.toAbsolutePath());
        }

        Charset codificacao = codificacaoInformada != null ? codificacaoInformada : DetectorCodificacao.detectar(bytes);
        String texto = DetectorCodificacao.removerBom(new String(bytes, codificacao));
        char delimitador = delimitadorInformado != null
                ? delimitadorInformado
                : DetectorCodificacao.detectarDelimitador(texto);

        CSVFormat formato = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimitador)
                .setIgnoreSurroundingSpaces(true)
                .setIgnoreEmptyLines(true)
                .build();

        List<LinhaTabela> linhas = new ArrayList<>();
        try (CSVParser parser = CSVParser.parse(texto, formato)) {
            for (CSVRecord registro : parser) {
                List<String> celulas = new ArrayList<>(registro.toList());
                if (celulas.stream().allMatch(c -> c == null || c.isBlank())) {
                    continue;
                }
                linhas.add(new LinhaTabela((int) registro.getRecordNumber(), celulas));
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new LeituraException("CSV inválido ou mal formatado '" + arquivo + "': " + e.getMessage(), e);
        }

        if (linhas.isEmpty()) {
            throw new LeituraException("O CSV não contém nenhuma linha com dados: " + arquivo.toAbsolutePath());
        }

        return new Tabela("", null, linhas);
    }
}
