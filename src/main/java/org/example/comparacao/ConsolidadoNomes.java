package org.example.comparacao;

import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;
import org.example.texto.NormalizadorNome;
import org.example.texto.Similaridade;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Visão consolidada de pacientes e dados de várias origens (por exemplo, o
 * resultado congelado de dois arquivos e um terceiro arquivo).
 *
 * <p>Cada origem gera uma coluna de convênio e uma de data, na ordem em que os
 * arquivos são informados. Os registros são agrupados pelo nome normalizado;
 * nomes com pequenos erros de grafia são reunidos pela similaridade.</p>
 */
public record ConsolidadoNomes(List<Linha> linhas, int origens, List<String> nomesOrigens) {

    private static final Set<String> PARTICULAS = Set.of("de", "da", "do", "das", "dos", "e");

    public ConsolidadoNomes {
        linhas = List.copyOf(linhas);
        nomesOrigens = List.copyOf(nomesOrigens);
    }

    public ConsolidadoNomes(List<Linha> linhas, int origens) {
        this(linhas, origens, List.of());
    }

    /**
     * Índices das origens que possuem pelo menos uma data preenchida.
     * Usado para não exibir colunas de data vazias.
     */
    public List<Integer> origensComData() {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < origens; i++) {
            for (Linha linha : linhas) {
                if (i < linha.datasPorOrigem().size()
                        && !linha.datasPorOrigem().get(i).isBlank()) {
                    indices.add(i);
                    break;
                }
            }
        }
        return List.copyOf(indices);
    }

    /** Uma linha por paciente, com os dados separados por origem. */
    public record Linha(String nome, List<Exame> examesDetalhados,
                        List<String> conveniosPorOrigem,
                        List<String> datasPorOrigem) {

        public Linha {
            examesDetalhados = List.copyOf(examesDetalhados);
            conveniosPorOrigem = List.copyOf(conveniosPorOrigem);
            datasPorOrigem = List.copyOf(datasPorOrigem);
        }

        /** Textos dos exames, sem repetição, na ordem em que apareceram. */
        public List<String> exames() {
            return examesDetalhados.stream().map(Exame::texto).toList();
        }
    }

    /**
     * Exame exibido no consolidado e os índices das origens (arquivos) em que
     * ele aparece, na ordem dos arquivos. O mesmo exame pode estar em mais de
     * uma origem e continua aparecendo uma única vez.
     */
    public record Exame(String texto, List<Integer> origens) {

        public Exame {
            origens = List.copyOf(origens);
        }

        public boolean presenteEm(int origem) {
            return origens.contains(origem);
        }
    }

    public static ConsolidadoNomes consolidar(FonteNomes... fontes) {
        List<FonteNomes> validas = new ArrayList<>();
        if (fontes != null) {
            for (FonteNomes fonte : fontes) {
                if (fonte != null) {
                    validas.add(fonte);
                }
            }
        }
        int origens = Math.max(1, validas.size());
        Map<String, Acumulado> porNome = new LinkedHashMap<>();
        List<String> nomesOrigens = new ArrayList<>(validas.size());
        for (FonteNomes fonte : validas) {
            nomesOrigens.add(nomeOrigem(fonte));
        }

        for (int origem = 0; origem < validas.size(); origem++) {
            for (RegistroNome registro : validas.get(origem).registros()) {
                String chave = registro.normalizado();
                if (chave == null || chave.isBlank()) {
                    continue;
                }
                porNome.computeIfAbsent(chave,
                                ignorado -> new Acumulado(chave, registro.original(), origens))
                        .adicionar(origem, registro);
            }
        }

        List<Acumulado> mesclados = new ArrayList<>();
        for (Acumulado grupo : porNome.values()) {
            Acumulado destino = null;
            for (Acumulado existente : mesclados) {
                if (mesmaPessoa(grupo.chave, existente.chave)) {
                    destino = existente;
                    break;
                }
            }
            if (destino == null) {
                mesclados.add(grupo);
            } else {
                destino.mesclar(grupo);
            }
        }

        List<Linha> linhas = new ArrayList<>(mesclados.size());
        for (Acumulado acumulado : mesclados) {
            linhas.add(acumulado.linha());
        }
        linhas.sort(Comparator.comparing(Linha::nome, String.CASE_INSENSITIVE_ORDER));

        return new ConsolidadoNomes(linhas, origens, nomesOrigens);
    }

    /** Nome amigável do arquivo de origem, sem extensão. */
    private static String nomeOrigem(FonteNomes fonte) {
        String nome = fonte.arquivo() == null
                ? ""
                : fonte.arquivo().getFileName().toString();
        if ("resultado-anterior.csv".equals(nome)) {
            return "Resultado anterior";
        }
        int ponto = nome.lastIndexOf('.');
        String base = ponto > 0 ? nome.substring(0, ponto) : nome;
        String baseNome = base.isBlank() ? "arquivo" : base;
        String aba = fonte.aba();
        return aba == null || aba.isBlank() ? baseNome : baseNome + " [" + aba + "]";
    }

    private static final class Acumulado {

        private final String chave;
        private final String nome;
        private final int origens;
        private final Map<String, ExameAcumulado> exames = new LinkedHashMap<>();
        private final List<Map<String, String>> convenios;
        private final List<Map<String, String>> datas;

        private Acumulado(String chave, String nome, int origens) {
            this.chave = chave;
            this.nome = nome == null ? "" : nome.strip();
            this.origens = origens;
            this.convenios = new ArrayList<>(origens);
            this.datas = new ArrayList<>(origens);
            for (int i = 0; i < origens; i++) {
                convenios.add(new LinkedHashMap<>());
                datas.add(new LinkedHashMap<>());
            }
        }

        private void adicionar(int origem, RegistroNome registro) {
            adicionarExame(exames, origem, registro.exame());
            adicionarValor(convenios.get(origem), registro.convenio());
            adicionarData(datas.get(origem), registro.data());
        }

        private void mesclar(Acumulado outro) {
            outro.exames.forEach((chave, exame) -> {
                ExameAcumulado destino = exames.computeIfAbsent(
                        chave, ignorado -> new ExameAcumulado(exame.texto));
                destino.origens.addAll(exame.origens);
            });
            for (int i = 0; i < origens; i++) {
                outro.convenios.get(i).forEach(convenios.get(i)::putIfAbsent);
                outro.datas.get(i).forEach(datas.get(i)::putIfAbsent);
            }
        }

        private static void adicionarExame(Map<String, ExameAcumulado> exames,
                                           int origem, String valor) {
            if (valor == null || valor.isBlank()) {
                return;
            }
            String limpo = valor.strip();
            String chave = NormalizadorNome.normalizar(limpo);
            if (chave.isEmpty()) {
                chave = limpo.toLowerCase(java.util.Locale.ROOT);
            }
            exames.computeIfAbsent(chave, ignorado -> new ExameAcumulado(limpo))
                    .origens.add(origem);
        }

        private static void adicionarValor(Map<String, String> valores, String valor) {
            if (valor == null || valor.isBlank()) {
                return;
            }
            String limpo = valor.strip();
            String chave = NormalizadorNome.normalizar(limpo);
            if (chave.isEmpty()) {
                chave = limpo.toLowerCase(java.util.Locale.ROOT);
            }
            valores.putIfAbsent(chave, limpo);
        }

        private static void adicionarData(Map<String, String> valores, String valor) {
            if (valor == null || valor.isBlank()) {
                return;
            }
            String exibicao = Datas.normalizar(valor);
            valores.putIfAbsent(exibicao, exibicao);
        }

        private Linha linha() {
            List<Exame> detalhados = new ArrayList<>(exames.size());
            for (ExameAcumulado exame : exames.values()) {
                detalhados.add(new Exame(exame.texto, new ArrayList<>(exame.origens)));
            }
            return new Linha(nome, detalhados,
                    juntarPorOrigem(convenios, false),
                    juntarPorOrigem(datas, true));
        }

        private List<String> juntarPorOrigem(List<Map<String, String>> valoresPorOrigem,
                                              boolean ordenarDatas) {
            List<String> resultado = new ArrayList<>(origens);
            for (Map<String, String> valores : valoresPorOrigem) {
                List<String> lista = new ArrayList<>(valores.values());
                if (ordenarDatas) {
                    lista.sort(comparadorDatas());
                }
                resultado.add(lista.isEmpty() ? "" : String.join("; ", lista));
            }
            return resultado;
        }

        private static final class ExameAcumulado {

            private final String texto;
            private final Set<Integer> origens = new LinkedHashSet<>();

            private ExameAcumulado(String texto) {
                this.texto = texto;
            }
        }
    }

    /**
     * Considera duas grafias como o mesmo paciente quando o texto sem espaços é
     * idêntico ou quando as palavras relevantes diferem por, no máximo, um
     * caractere e têm alta similaridade. Partículas como "de", "da" e "dos" são
     * ignoradas.
     */
    static boolean mesmaPessoa(String nome1, String nome2) {
        if (nome1 == null || nome2 == null) {
            return false;
        }
        if (nome1.equals(nome2)) {
            return true;
        }
        String semEspacos1 = nome1.replace(" ", "");
        String semEspacos2 = nome2.replace(" ", "");
        if (semEspacos1.equals(semEspacos2)) {
            return true;
        }

        List<String> tokens1 = tokens(nome1);
        List<String> tokens2 = tokens(nome2);
        if (tokens1.size() != tokens2.size()) {
            return false;
        }
        if (tokens1.equals(tokens2)) {
            return true;
        }

        for (int i = 0; i < tokens1.size(); i++) {
            String token1 = tokens1.get(i);
            String token2 = tokens2.get(i);
            if (token1.equals(token2)) {
                continue;
            }
            if (Math.abs(token1.length() - token2.length()) > 1) {
                return false;
            }
            if (Similaridade.jaroWinkler(token1, token2) < 0.95) {
                return false;
            }
        }
        return true;
    }

    private static List<String> tokens(String nome) {
        return Arrays.stream(nome.split(" "))
                .filter(token -> !token.isBlank() && !PARTICULAS.contains(token))
                .toList();
    }

    private static Comparator<String> comparadorDatas() {
        return (primeira, segunda) -> {
            LocalDate data1 = Datas.interpretar(primeira);
            LocalDate data2 = Datas.interpretar(segunda);
            if (data1 != null && data2 != null) {
                return data1.compareTo(data2);
            }
            if (data1 != null) {
                return -1;
            }
            if (data2 != null) {
                return 1;
            }
            return primeira.compareTo(segunda);
        };
    }
}
