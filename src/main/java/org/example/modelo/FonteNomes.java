package org.example.modelo;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Resultado da leitura de um arquivo: os nomes encontrados e informações
 * sobre a origem (arquivo, tipo, aba, coluna utilizada).
 */
public record FonteNomes(
        Path arquivo,
        TipoArquivo tipo,
        String aba,
        String local,
        String coluna,
        List<RegistroNome> registros) {

    public FonteNomes {
        registros = List.copyOf(registros);
    }

    public int totalRegistros() {
        return registros.size();
    }

    public long totalNomesDistintos() {
        return registros.stream()
                .map(RegistroNome::normalizado)
                .distinct()
                .count();
    }

    /** Há pelo menos um registro com exame preenchido nesta origem? */
    public boolean possuiExames() {
        return registros.stream()
                .anyMatch(registro -> registro.exame() != null && !registro.exame().isBlank());
    }

    /** Há pelo menos um registro com convênio preenchido nesta origem? */
    public boolean possuiConvenios() {
        return registros.stream()
                .anyMatch(registro -> registro.convenio() != null && !registro.convenio().isBlank());
    }

    /** Agrupa os registros pela forma normalizada do nome, preservando a ordem de leitura. */
    public Map<String, List<RegistroNome>> agrupados() {
        return registros.stream()
                .collect(Collectors.groupingBy(RegistroNome::normalizado, LinkedHashMap::new, Collectors.toList()));
    }

    /** Nome amigável da origem: a aba, quando existir; caso contrário, o próprio tipo. */
    public String rotuloOrigem() {
        return aba == null || aba.isBlank() ? tipo.rotulo() : aba;
    }
}
