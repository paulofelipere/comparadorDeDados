package org.example.modelo;

import java.util.List;

/**
 * Uma linha lida de um arquivo, já com o número da linha de origem.
 */
public record LinhaTabela(int numero, List<String> celulas) {

    public LinhaTabela {
        celulas = List.copyOf(celulas);
    }

    public String valor(int indice) {
        if (indice < 0 || indice >= celulas.size()) {
            return "";
        }
        String valor = celulas.get(indice);
        return valor == null ? "" : valor.strip();
    }

    public int largura() {
        return celulas.size();
    }
}
