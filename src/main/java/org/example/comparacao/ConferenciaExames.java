package org.example.comparacao;

import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;
import org.example.texto.NormalizadorNome;
import org.example.texto.SimilaridadeExame;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Junta os dados dos dois arquivos por paciente e confere, exame a exame, se o
 * procedimento realmente consta nos dois lados.
 *
 * <p>Os nomes dos exames são comparados após normalização (sem acentos, maiúsculas
 * e pontuação) e por um algoritmo que entende abreviações, sinônimos e pequenas
 * diferenças de grafia (veja {@link SimilaridadeExame}). O limiar padrão é
 * {@link #LIMIAR_EXAME}, mas pode ser ajustado em {@link #gerar(ResultadoComparacao, double)}.</p>
 */
public final class ConferenciaExames {

    /** Similaridade mínima padrão para tratar dois nomes de exame como o mesmo procedimento. */
    public static final double LIMIAR_EXAME = SimilaridadeExame.LIMIAR;

    private ConferenciaExames() {
    }

    /**
     * Gera uma linha por paciente/exame dos dois arquivos, usando o limiar padrão de
     * semelhança de exames.
     */
    public static List<ConferenciaExame> gerar(ResultadoComparacao resultado) {
        return gerar(resultado, LIMIAR_EXAME);
    }

    /**
     * Gera uma linha por paciente/exame dos dois arquivos, usando os pareamentos de
     * pacientes já calculados na comparação (idênticos e semelhantes).
     *
     * @param limiar semelhança mínima entre exames, de 0.0 a 1.0 (ex.: 0.80)
     */
    public static List<ConferenciaExame> gerar(ResultadoComparacao resultado, double limiar) {
        if (limiar <= 0.0 || limiar > 1.0) {
            throw new IllegalArgumentException("O limiar de semelhança de exames deve estar entre 0 e 1.");
        }
        if (!possuiExames(resultado.origem1()) || !possuiExames(resultado.origem2())) {
            return List.of();
        }
        List<ConferenciaExame> linhas = new ArrayList<>();
        Set<String> pacientesPareados = new HashSet<>();
        Map<String, List<String>> datas1 = datasPorExame(resultado.origem1());
        Map<String, List<String>> datas2 = datasPorExame(resultado.origem2());
        String nome1 = nomeArquivo(resultado.origem1());
        String nome2 = nomeArquivo(resultado.origem2());

        for (NomeIgual igual : resultado.iguais()) {
            pacientesPareados.add(igual.normalizado());
            linhas.addAll(conferir(igual.normalizado(), igual.normalizado(), igual.nome1(),
                    igual.exames1(), igual.exames2(), datas1, datas2, limiar, nome1, nome2));
        }

        for (ParSemelhante par : resultado.semelhantes()) {
            String chave1 = NormalizadorNome.normalizar(par.nome1());
            String chave2 = NormalizadorNome.normalizar(par.nome2());
            pacientesPareados.add(chave1);
            pacientesPareados.add(chave2);
            linhas.addAll(conferir(chave1, chave2, par.nome1(),
                    par.exames1(), par.exames2(), datas1, datas2, limiar, nome1, nome2));
        }

        linhas.addAll(somenteEmUmArquivo(resultado.somente1(), pacientesPareados,
                "Não consta no arquivo " + nome2));
        linhas.addAll(somenteEmUmArquivo(resultado.somente2(), pacientesPareados,
                "Não consta no arquivo " + nome1));

        linhas.sort(Comparator
                .comparing((ConferenciaExame c) -> NormalizadorNome.normalizar(c.paciente()))
                .thenComparing(c -> NormalizadorNome.normalizar(c.exame()))
                .thenComparing(c -> NormalizadorNome.normalizar(c.motivo())));
        return List.copyOf(linhas);
    }

    /**
     * Indica se a fonte possui pelo menos um exame/procedimento preenchido.
     * Arquivos só com nomes (sem coluna de exame) não participam da conferência.
     */
    public static boolean possuiExames(FonteNomes fonte) {
        if (fonte == null) {
            return false;
        }
        for (RegistroNome registro : fonte.registros()) {
            if (registro.exame() != null && !registro.exame().isBlank()) {
                return true;
            }
        }
        return false;
    }

    private static List<ConferenciaExame> conferir(String paciente1,
                                                   String paciente2,
                                                   String paciente,
                                                   List<String> exames1,
                                                   List<String> exames2,
                                                   Map<String, List<String>> datas1,
                                                   Map<String, List<String>> datas2,
                                                   double limiar,
                                                   String nome1,
                                                   String nome2) {
        List<String> primeiro = limpar(exames1);
        List<String> segundo = limpar(exames2);
        Map<Integer, Par> pareados = parear(primeiro, segundo, limiar);

        List<ConferenciaExame> linhas = new ArrayList<>();
        Set<Integer> usadosNoSegundo = new HashSet<>();

        for (int i = 0; i < primeiro.size(); i++) {
            String exame = primeiro.get(i);
            Par par = pareados.get(i);
            if (par == null) {
                par = melhor(exame, segundo, limiar);
            }
            List<String> datasDoPrimeiro = datas(datas1, paciente1, exame);
            if (par == null) {
                linhas.add(new ConferenciaExame(paciente, exame, false,
                        "Não consta no arquivo " + nome2, Datas.texto(datasDoPrimeiro)));
            } else {
                usadosNoSegundo.add(par.indice());
                List<String> datasDoSegundo = datas(datas2, paciente2, segundo.get(par.indice()));
                linhas.add(new ConferenciaExame(paciente, exame, true,
                        motivoConfirmado(exame, segundo.get(par.indice()), par.similaridade(), nome2),
                        Datas.comparacao(datasDoPrimeiro, datasDoSegundo)));
            }
        }

        for (int j = 0; j < segundo.size(); j++) {
            if (usadosNoSegundo.contains(j)) {
                continue;
            }
            String exame = segundo.get(j);
            Par par = melhor(exame, primeiro, limiar);
            List<String> datasDoSegundo = datas(datas2, paciente2, exame);
            if (par == null) {
                linhas.add(new ConferenciaExame(paciente, exame, false,
                        "Não consta no arquivo " + nome1, Datas.texto(datasDoSegundo)));
            } else {
                List<String> datasDoPrimeiro = datas(datas1, paciente1, primeiro.get(par.indice()));
                linhas.add(new ConferenciaExame(paciente, exame, true,
                        motivoConfirmado(exame, primeiro.get(par.indice()), par.similaridade(), nome1),
                        Datas.comparacao(datasDoPrimeiro, datasDoSegundo)));
            }
        }
        return linhas;
    }

    private static List<String> datas(Map<String, List<String>> datas, String paciente, String exame) {
        if (paciente == null || exame == null || exame.isBlank()) {
            return List.of();
        }
        List<String> encontradas = datas.get(chaveData(paciente, exame));
        return encontradas == null ? List.of() : encontradas;
    }

    /** Datas por paciente + exame canônico, preservando a ordem de leitura. */
    private static Map<String, List<String>> datasPorExame(FonteNomes fonte) {
        Map<String, List<String>> datas = new LinkedHashMap<>();
        if (fonte == null) {
            return datas;
        }
        for (RegistroNome registro : fonte.registros()) {
            if (registro.exame() == null || registro.exame().isBlank()
                    || registro.data().isBlank()) {
                continue;
            }
            datas.computeIfAbsent(chaveData(registro.normalizado(), registro.exame()),
                    chave -> new ArrayList<>()).add(registro.data());
        }
        return datas;
    }

    private static String chaveData(String pacienteNormalizado, String exame) {
        return pacienteNormalizado + '\u0000' + SimilaridadeExame.canonico(exame);
    }

    /** Melhor correspondência de um exame em outra lista, ou {@code null} se nenhuma atinge o limiar. */
    private static Par melhor(String exame, List<String> candidatos, double limiar) {
        Par melhor = null;
        for (int i = 0; i < candidatos.size(); i++) {
            double similaridade = similaridade(exame, candidatos.get(i));
            if (similaridade + 1e-9 >= limiar
                    && (melhor == null || similaridade > melhor.similaridade())) {
                melhor = new Par(i, similaridade);
            }
        }
        return melhor;
    }

    private static Map<Integer, Par> parear(List<String> primeiro, List<String> segundo,
                                            double limiar) {
        List<Candidato> candidatos = new ArrayList<>();
        for (int i = 0; i < primeiro.size(); i++) {
            for (int j = 0; j < segundo.size(); j++) {
                double similaridade = similaridade(primeiro.get(i), segundo.get(j));
                if (similaridade + 1e-9 >= limiar) {
                    candidatos.add(new Candidato(i, j, similaridade));
                }
            }
        }

        candidatos.sort(Comparator.comparingDouble(Candidato::similaridade).reversed()
                .thenComparingInt(Candidato::indice1)
                .thenComparingInt(Candidato::indice2));

        Map<Integer, Par> pareados = new LinkedHashMap<>();
        Set<Integer> usadosNoSegundo = new HashSet<>();
        for (Candidato candidato : candidatos) {
            if (pareados.containsKey(candidato.indice1())
                    || usadosNoSegundo.contains(candidato.indice2())) {
                continue;
            }
            pareados.put(candidato.indice1(),
                    new Par(candidato.indice2(), candidato.similaridade()));
            usadosNoSegundo.add(candidato.indice2());
        }
        return pareados;
    }

    private static String motivoConfirmado(String exame, String contraparte, double similaridade,
                                           String arquivoContraparte) {
        String normalizado = NormalizadorNome.normalizar(exame);
        if (normalizado.equals(NormalizadorNome.normalizar(contraparte))) {
            return "Confirmado nos dois arquivos";
        }
        if (SimilaridadeExame.canonico(exame).equals(SimilaridadeExame.canonico(contraparte))) {
            return String.format(Locale.ROOT,
                    "Confirmado nos dois arquivos — equivalente em %s: \"%s\"",
                    arquivoContraparte, contraparte);
        }
        return String.format(Locale.ROOT,
                "Confirmado nos dois arquivos — em %s: \"%s\" (%.0f%% de semelhança)",
                arquivoContraparte, contraparte, similaridade * 100.0);
    }

    /** Nome do arquivo usado nas mensagens; a base congelada não tem arquivo real. */
    private static String nomeArquivo(FonteNomes fonte) {
        if (fonte == null || fonte.arquivo() == null
                || fonte.arquivo().getFileName() == null) {
            return "arquivo";
        }
        String nome = fonte.arquivo().getFileName().toString();
        return "resultado-anterior.csv".equals(nome) ? "Resultado anterior" : nome;
    }

    private static double similaridade(String exame1, String exame2) {
        String primeiro = NormalizadorNome.normalizar(exame1);
        String segundo = NormalizadorNome.normalizar(exame2);
        if (primeiro.isEmpty() || segundo.isEmpty()) {
            return 0.0;
        }
        if (primeiro.equals(segundo)) {
            return 1.0;
        }
        return SimilaridadeExame.calcular(primeiro, segundo);
    }

    private static List<String> limpar(List<String> exames) {
        if (exames == null) {
            return List.of();
        }
        Map<String, String> unicos = new LinkedHashMap<>();
        for (String exame : exames) {
            if (exame == null || exame.isBlank()) {
                continue;
            }
            String limpo = exame.strip();
            String chave = SimilaridadeExame.canonico(limpo);
            if (chave.isBlank()) {
                chave = NormalizadorNome.normalizar(limpo);
            }
            unicos.putIfAbsent(chave, limpo);
        }
        return List.copyOf(unicos.values());
    }

    private static List<ConferenciaExame> somenteEmUmArquivo(List<RegistroNome> registros,
                                                             Set<String> pacientesPareados,
                                                             String motivo) {
        Map<String, ConferenciaExame> unicos = new LinkedHashMap<>();
        Map<String, List<String>> datas = new LinkedHashMap<>();
        for (RegistroNome registro : registros) {
            if (pacientesPareados.contains(registro.normalizado())
                    || registro.exame() == null || registro.exame().isBlank()) {
                continue;
            }
            String chave = chaveData(registro.normalizado(), registro.exame());
            unicos.putIfAbsent(chave,
                    new ConferenciaExame(registro.original(), registro.exame().strip(), false, motivo));
            if (!registro.data().isBlank()) {
                datas.computeIfAbsent(chave, k -> new ArrayList<>()).add(registro.data());
            }
        }
        List<ConferenciaExame> linhas = new ArrayList<>();
        for (Map.Entry<String, ConferenciaExame> entrada : unicos.entrySet()) {
            ConferenciaExame base = entrada.getValue();
            linhas.add(new ConferenciaExame(base.paciente(), base.exame(), false, motivo,
                    Datas.texto(datas.getOrDefault(entrada.getKey(), List.of()))));
        }
        return linhas;
    }

    private record Candidato(int indice1, int indice2, double similaridade) {
    }

    private record Par(int indice, double similaridade) {
    }
}
