package org.example.comparacao;

import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;
import org.example.texto.NormalizadorNome;
import org.example.texto.Similaridade;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compara os nomes e os dados complementares (exame e convênio) das duas fontes.
 *
 * <p>Os nomes são comparados sem acentos, maiúsculas e espaços extras. Quando há mais de
 * um registro para o mesmo nome, os exames e convênios são reunidos em conjuntos. Nomes que
 * não coincidem podem ser pareados por similaridade.</p>
 */
public final class ComparadorNomes {

    private static final Comparator<String> POR_NOME =
            Comparator.comparing(NormalizadorNome::normalizar).thenComparing(Comparator.naturalOrder());

    private final double limiar;
    private final boolean usarSimilaridade;

    public ComparadorNomes(double limiar, boolean usarSimilaridade) {
        if (limiar <= 0.0 || limiar > 1.0) {
            throw new IllegalArgumentException("O limiar de similaridade deve estar entre 0 e 1 (ex.: 0.88).");
        }
        this.limiar = limiar;
        this.usarSimilaridade = usarSimilaridade;
    }

    public ResultadoComparacao comparar(FonteNomes origem1, FonteNomes origem2) {
        Map<String, List<RegistroNome>> nomes1 = origem1.agrupados();
        Map<String, List<RegistroNome>> nomes2 = origem2.agrupados();

        Set<String> todasAsChaves = new java.util.TreeSet<>(POR_NOME);
        todasAsChaves.addAll(nomes1.keySet());
        todasAsChaves.addAll(nomes2.keySet());

        List<NomeIgual> iguais = new ArrayList<>();
        List<RegistroNome> somente1 = new ArrayList<>();
        List<RegistroNome> somente2 = new ArrayList<>();

        for (String chave : todasAsChaves) {
            List<RegistroNome> noPrimeiro = nomes1.get(chave);
            List<RegistroNome> noSegundo = nomes2.get(chave);
            if (noPrimeiro != null && noSegundo != null) {
                RegistroNome primeiro = noPrimeiro.get(0);
                RegistroNome segundo = noSegundo.get(0);
                iguais.add(new NomeIgual(
                        chave,
                        primeiro.original(), primeiro.linha(),
                        segundo.original(), segundo.linha(),
                        valores(noPrimeiro, RegistroNome::exame),
                        valores(noPrimeiro, RegistroNome::convenio),
                        valores(noSegundo, RegistroNome::exame),
                        valores(noSegundo, RegistroNome::convenio),
                        datas(noPrimeiro),
                        datas(noSegundo)));
            } else if (noPrimeiro != null) {
                somente1.addAll(noPrimeiro);
            } else {
                somente2.addAll(noSegundo);
            }
        }

        List<ParSemelhante> semelhantes = usarSimilaridade
                ? parearSemelhantes(somente1, somente2)
                : List.of();

        return new ResultadoComparacao(
                origem1,
                origem2,
                iguais,
                somente1,
                somente2,
                semelhantes,
                duplicados(nomes1),
                duplicados(nomes2));
    }

    private List<ParSemelhante> parearSemelhantes(List<RegistroNome> somente1,
                                                  List<RegistroNome> somente2) {
        Map<String, List<RegistroNome>> grupos1 = agrupar(somente1);
        Map<String, List<RegistroNome>> grupos2 = agrupar(somente2);

        List<Candidato> candidatos = new ArrayList<>();
        for (Map.Entry<String, List<RegistroNome>> primeiro : grupos1.entrySet()) {
            for (Map.Entry<String, List<RegistroNome>> segundo : grupos2.entrySet()) {
                double similaridade = Similaridade.calcular(primeiro.getKey(), segundo.getKey());
                if (similaridade >= limiar && similaridade < 1.0) {
                    candidatos.add(new Candidato(primeiro.getKey(), primeiro.getValue(),
                            segundo.getKey(), segundo.getValue(), similaridade));
                }
            }
        }

        candidatos.sort(Comparator.comparingDouble(Candidato::similaridade).reversed()
                .thenComparing(c -> c.nome1())
                .thenComparing(c -> c.nome2()));

        Set<String> primeirosUsados = new HashSet<>();
        Set<String> segundosUsados = new HashSet<>();
        List<ParSemelhante> pares = new ArrayList<>();
        for (Candidato candidato : candidatos) {
            if (primeirosUsados.contains(candidato.nome1())
                    || segundosUsados.contains(candidato.nome2())) {
                continue;
            }
            primeirosUsados.add(candidato.nome1());
            segundosUsados.add(candidato.nome2());

            RegistroNome primeiro = candidato.registros1().get(0);
            RegistroNome segundo = candidato.registros2().get(0);
            pares.add(new ParSemelhante(
                    primeiro.original(), primeiro.linha(),
                    segundo.original(), segundo.linha(),
                    candidato.similaridade(),
                    valores(candidato.registros1(), RegistroNome::exame),
                    valores(candidato.registros1(), RegistroNome::convenio),
                    valores(candidato.registros2(), RegistroNome::exame),
                    valores(candidato.registros2(), RegistroNome::convenio),
                    datas(candidato.registros1()),
                    datas(candidato.registros2())));
        }
        return pares;
    }

    private static Map<String, List<RegistroNome>> agrupar(List<RegistroNome> registros) {
        Map<String, List<RegistroNome>> grupos = new LinkedHashMap<>();
        for (RegistroNome registro : registros) {
            grupos.computeIfAbsent(registro.normalizado(), chave -> new ArrayList<>()).add(registro);
        }
        return grupos;
    }

    private static List<String> valores(List<RegistroNome> registros,
                                        java.util.function.Function<RegistroNome, String> extrator) {
        Set<String> chaves = new HashSet<>();
        List<String> valores = new ArrayList<>();
        for (RegistroNome registro : registros) {
            String valor = extrator.apply(registro);
            if (valor != null && !valor.isBlank()) {
                String limpo = valor.strip();
                if (chaves.add(NormalizadorNome.normalizar(limpo))) {
                    valores.add(limpo);
                }
            }
        }
        return List.copyOf(valores);
    }

    private static List<String> datas(List<RegistroNome> registros) {
        Set<String> chaves = new HashSet<>();
        List<String> datas = new ArrayList<>();
        for (RegistroNome registro : registros) {
            String data = registro.data();
            if (data != null && !data.isBlank()) {
                String limpa = data.strip();
                if (chaves.add(NormalizadorNome.normalizar(limpa))) {
                    datas.add(limpa);
                }
            }
        }
        return List.copyOf(datas);
    }

    private static List<Duplicado> duplicados(Map<String, List<RegistroNome>> porNome) {
        Map<String, List<RegistroNome>> registros = new LinkedHashMap<>();
        for (List<RegistroNome> lista : porNome.values()) {
            for (RegistroNome registro : lista) {
                String chave = registro.normalizado()
                        + "\u0000" + NormalizadorNome.normalizar(registro.exame())
                        + "\u0000" + NormalizadorNome.normalizar(registro.convenio());
                registros.computeIfAbsent(chave, k -> new ArrayList<>()).add(registro);
            }
        }

        return registros.values().stream()
                .filter(lista -> lista.size() > 1)
                .map(lista -> {
                    RegistroNome primeiro = lista.get(0);
                    return new Duplicado(primeiro.original(), primeiro.exame(), primeiro.convenio(),
                            lista.stream().map(RegistroNome::linha).toList(), datas(lista));
                })
                .sorted(Comparator.comparing((Duplicado d) -> NormalizadorNome.normalizar(d.nome()))
                        .thenComparing(d -> NormalizadorNome.normalizar(d.exame()))
                        .thenComparing(d -> NormalizadorNome.normalizar(d.convenio())))
                .toList();
    }

    private record Candidato(
            String nome1,
            List<RegistroNome> registros1,
            String nome2,
            List<RegistroNome> registros2,
            double similaridade) {
    }
}
