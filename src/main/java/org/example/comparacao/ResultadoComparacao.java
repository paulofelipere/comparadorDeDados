package org.example.comparacao;

import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;

import java.util.List;

/**
 * Resultado completo da comparação entre os nomes das duas origens.
 */
public record ResultadoComparacao(
        FonteNomes origem1,
        FonteNomes origem2,
        List<NomeIgual> iguais,
        List<RegistroNome> somente1,
        List<RegistroNome> somente2,
        List<ParSemelhante> semelhantes,
        List<Duplicado> duplicados1,
        List<Duplicado> duplicados2) {

    public ResultadoComparacao {
        iguais = List.copyOf(iguais);
        somente1 = List.copyOf(somente1);
        somente2 = List.copyOf(somente2);
        semelhantes = List.copyOf(semelhantes);
        duplicados1 = List.copyOf(duplicados1);
        duplicados2 = List.copyOf(duplicados2);
    }

    public int quantidadeIguais() {
        return iguais.size();
    }

    public int quantidadeIguaisComGrafiaDiferente() {
        return (int) iguais.stream().filter(NomeIgual::grafiaDiferente).count();
    }

    public int quantidadeDadosDiferentes() {
        return (int) iguais.stream().filter(NomeIgual::dadosDiferentes).count();
    }

    public int quantidadeIguaisIdenticos() {
        return (int) iguais.stream()
                .filter(igual -> !igual.grafiaDiferente() && !igual.dadosDiferentes())
                .count();
    }

    /**
     * Há diferença quando algum nome existe apenas em um dos arquivos, quando há
     * grafias diferentes para o mesmo nome, exames/convênios diferentes, pares
     * semelhantes ou nomes duplicados.
     */
    public boolean temDiferencas() {
        return !somente1.isEmpty()
                || !somente2.isEmpty()
                || !semelhantes.isEmpty()
                || !duplicados1.isEmpty()
                || !duplicados2.isEmpty()
                || quantidadeIguaisComGrafiaDiferente() > 0
                || quantidadeDadosDiferentes() > 0;
    }
}
