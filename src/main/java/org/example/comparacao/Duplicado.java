package org.example.comparacao;

import java.util.List;

/**
 * Registro repetido dentro do mesmo arquivo.
 *
 * @param nome     grafia original da primeira ocorrência
 * @param exame    exame associado ao registro repetido
 * @param convenio convênio associado ao registro repetido
 * @param linhas   todas as linhas em que o mesmo registro aparece
 * @param datas    todas as datas encontradas para o registro repetido
 */
public record Duplicado(String nome, String exame, String convenio,
                        List<Integer> linhas, List<String> datas) {

    public Duplicado {
        linhas = List.copyOf(linhas);
        datas = List.copyOf(datas);
        exame = exame == null ? "" : exame.strip();
        convenio = convenio == null ? "" : convenio.strip();
    }

    public Duplicado(String nome, String exame, String convenio, List<Integer> linhas) {
        this(nome, exame, convenio, linhas, List.of());
    }

    public Duplicado(String nome, List<Integer> linhas) {
        this(nome, "", "", linhas, List.of());
    }

    public boolean temDadosComplementares() {
        return !exame.isEmpty() || !convenio.isEmpty() || !datas.isEmpty();
    }
}
