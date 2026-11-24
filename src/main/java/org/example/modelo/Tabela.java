package org.example.modelo;

import java.util.List;

/**
 * Conteúdo bruto de um arquivo lido (CSV ou planilha), antes da escolha da coluna de nomes.
 *
 * @param local    descrição da origem, por exemplo: {@code aba "Pessoas"}
 * @param nomeAba  nome da aba quando a origem é uma planilha; {@code null} para CSV
 * @param linhas   linhas na ordem em que aparecem no arquivo
 */
public record Tabela(String local, String nomeAba, List<LinhaTabela> linhas) {

    public Tabela {
        linhas = List.copyOf(linhas);
    }
}
