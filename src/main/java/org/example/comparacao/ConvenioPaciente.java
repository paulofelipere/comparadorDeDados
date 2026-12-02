package org.example.comparacao;

import org.example.modelo.RegistroNome;
import org.example.texto.NormalizadorNome;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Comparação dos convênios e exames de um paciente.
 *
 * <p>O nome é exibido uma única vez. A lista inclui os pacientes presentes nos
 * dois arquivos, os que existem em apenas um deles e os que não têm convênio.
 * As listas preservam os valores originais; a comparação dos convênios usa
 * {@link Convenios#canonico(String)}, portanto {@code SUS CONTRATO} é tratado
 * como equivalente a {@code SUS}.</p>
 */
public record ConvenioPaciente(
        String nome,
        List<String> exames1,
        List<String> convenios1,
        List<String> exames2,
        List<String> convenios2,
        boolean diferentes) {

    public ConvenioPaciente {
        exames1 = List.copyOf(exames1);
        convenios1 = List.copyOf(convenios1);
        exames2 = List.copyOf(exames2);
        convenios2 = List.copyOf(convenios2);
    }

    /**
     * Gera uma linha por paciente. Retorna uma lista vazia quando um dos
     * arquivos não possui coluna de convênio.
     */
    public static List<ConvenioPaciente> comparar(ResultadoComparacao resultado) {
        if (resultado == null || !resultado.conveniosComparaveis()) {
            return List.of();
        }
        List<ConvenioPaciente> linhas = new ArrayList<>();
        for (NomeIgual igual : resultado.iguais()) {
            linhas.add(new ConvenioPaciente(
                    igual.nome1(),
                    igual.exames1(),
                    igual.convenios1(),
                    igual.exames2(),
                    igual.convenios2(),
                    igual.conveniosDiferentes()));
        }
        adicionarExclusivos(linhas, resultado.somente1(), true);
        adicionarExclusivos(linhas, resultado.somente2(), false);
        linhas.sort(Comparator.comparing(
                linha -> NormalizadorNome.normalizar(linha.nome()),
                String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(linhas);
    }

    public String exames1Texto() {
        return texto(exames1);
    }

    public String convenios1Texto() {
        return texto(convenios1);
    }

    public String exames2Texto() {
        return texto(exames2);
    }

    public String convenios2Texto() {
        return texto(convenios2);
    }

    private static void adicionarExclusivos(List<ConvenioPaciente> linhas,
                                            List<RegistroNome> registros,
                                            boolean arquivo1) {
        Map<String, List<RegistroNome>> grupos = new LinkedHashMap<>();
        for (RegistroNome registro : registros) {
            grupos.computeIfAbsent(registro.normalizado(),
                            ignorado -> new ArrayList<>())
                    .add(registro);
        }
        for (List<RegistroNome> grupo : grupos.values()) {
            List<String> exames = valores(grupo, RegistroNome::exame);
            List<String> convenios = valores(grupo, RegistroNome::convenio);
            linhas.add(new ConvenioPaciente(
                    grupo.get(0).original(),
                    arquivo1 ? exames : List.of(),
                    arquivo1 ? convenios : List.of(),
                    arquivo1 ? List.of() : exames,
                    arquivo1 ? List.of() : convenios,
                    true));
        }
    }

    private static List<String> valores(List<RegistroNome> registros,
                                        java.util.function.Function<RegistroNome, String> extrator) {
        Set<String> chaves = new HashSet<>();
        List<String> valores = new ArrayList<>();
        for (RegistroNome registro : registros) {
            String valor = extrator.apply(registro);
            if (valor == null || valor.isBlank()) {
                continue;
            }
            String limpo = valor.strip();
            if (chaves.add(NormalizadorNome.normalizar(limpo))) {
                valores.add(limpo);
            }
        }
        return List.copyOf(valores);
    }

    private static String texto(List<String> valores) {
        return valores.isEmpty() ? "—" : String.join("; ", valores);
    }
}

