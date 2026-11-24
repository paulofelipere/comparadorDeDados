package org.example.comparacao;

import java.util.List;

/**
 * Par de nomes que não são idênticos, mas têm alta similaridade
 * (possivelmente a mesma pessoa com erro de digitação ou sobrenome adicional).
 *
 * @param similaridade valor entre 0.0 e 1.0
 */
public record ParSemelhante(
        String nome1, int linha1,
        String nome2, int linha2,
        double similaridade,
        List<String> exames1,
        List<String> convenios1,
        List<String> exames2,
        List<String> convenios2,
        List<String> datas1,
        List<String> datas2) {

    public ParSemelhante {
        exames1 = List.copyOf(exames1);
        convenios1 = List.copyOf(convenios1);
        exames2 = List.copyOf(exames2);
        convenios2 = List.copyOf(convenios2);
        datas1 = List.copyOf(datas1);
        datas2 = List.copyOf(datas2);
    }

    public ParSemelhante(String nome1, int linha1, String nome2, int linha2, double similaridade,
                         List<String> exames1, List<String> convenios1,
                         List<String> exames2, List<String> convenios2) {
        this(nome1, linha1, nome2, linha2, similaridade,
                exames1, convenios1, exames2, convenios2, List.of(), List.of());
    }

    public ParSemelhante(String nome1, int linha1, String nome2, int linha2, double similaridade) {
        this(nome1, linha1, nome2, linha2, similaridade,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public String exames1Texto() {
        return String.join("; ", exames1);
    }

    public String convenios1Texto() {
        return String.join("; ", convenios1);
    }

    public String exames2Texto() {
        return String.join("; ", exames2);
    }

    public String convenios2Texto() {
        return String.join("; ", convenios2);
    }
}
