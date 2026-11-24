package org.example.texto;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Similaridade específica para nomes de exames/procedimentos.
 *
 * <p>Os exames variam muito entre sistemas: abreviações ({@code USG}, {@code RX},
 * {@code TC}), palavras coladas ({@code ToraxPA}, {@code ColLombosacraAP}),
 * incidências ({@code AP}, {@code PA}, {@code PERFIL}), lados ({@code D}, {@code E}),
 * ordem das palavras, sinônimos ({@code TIBIO-TARSICA} × {@code TORNOZELO}) e
 * pequenos erros de digitação.</p>
 *
 * <p>O algoritmo:</p>
 * <ol>
 *   <li>normaliza e troca expressões equivalentes por uma forma única;</li>
 *   <li>segmenta palavras coladas com um dicionário de termos de exames;</li>
 *   <li>expande abreviações e sinônimos e descarta ligações, termos genéricos,
 *       qualificadores e incidências;</li>
 *   <li>normaliza lados ({@code D} → direito, {@code E} → esquerdo);</li>
 *   <li>compara a modalidade (radiografia, tomografia, ressonância...) e recusa
 *       modalidades diferentes;</li>
 *   <li>pareia os tokens restantes (ordem livre) por igualdade, prefixo ou
 *       similaridade de caracteres, combinando cobertura e contenção.</li>
 * </ol>
 *
 * <p>Assim, {@code RADIOGRAFIA DE TORAX (PA E PERFIL)} equivale a
 * {@code ToraxPerfil}, mas {@code RADIOGRAFIA DE TORAX} continua diferente de
 * {@code COLUNA TORACICA}, de {@code RESSONANCIA DE TORAX} e de
 * {@code RADIOGRAFIA DE TORAX COM CONTRASTE}.</p>
 */
public final class SimilaridadeExame {

    /** Similaridade mínima para considerar dois exames como o mesmo procedimento. */
    public static final double LIMIAR = 0.80;

    private static final double PESO_COBERTURA = 0.6;
    private static final double PESO_CONTENCAO = 0.4;
    private static final double LIMIAR_TOKEN = 0.86;
    private static final double PESO_PREFIXO = 0.92;

    /** Ligações e termos que nunca distinguem um exame. */
    private static final Set<String> LIGACOES = Set.of(
            "DE", "DA", "DO", "DAS", "DOS", "EM", "NO", "NA", "NOS", "NAS",
            "PARA", "POR", "AO", "AOS", "OU", "TRES", "DUAS", "UMA", "QUATRO", "CINCO");

    /** Termos genéricos que aparecem em qualquer exame. */
    private static final Set<String> GENERICOS = Set.of(
            "TESTE", "EXAME", "EXAMES", "DOSAGEM", "ANALISE", "DETERMINACAO",
            "PESQUISA", "CONTAGEM", "TIPO", "ARTICULACAO", "REGIAO", "OSSOS", "OSSO",
            "TRATAMENTO", "APLICACAO", "AVALIACAO");

    /** Qualificadores que não mudam o procedimento realizado. */
    private static final Set<String> QUALIFICADORES = Set.of(
            "COMPLETO", "COMPLETA", "TOTAL", "SIMPLES", "SERICO", "SERICA",
            "ULTRA", "SENSIVEL", "JEJUM", "BASAL", "REPOUSO", "HIDROXI",
            "PEDIATRICO", "PEDIATRICA", "COMPUTADORIZADA", "COMPUTADORIZADO",
            "MAGNETICA", "MAGNETICO");

    private static final Set<String> PALAVRAS_IGNORADAS = uniao(
            LIGACOES, GENERICOS, QUALIFICADORES);

    /**
     * Incidências/posições radiográficas: não mudam o exame realizado, apenas a
     * técnica usada.
     */
    private static final Set<String> INCIDENCIAS = Set.of(
            "AP", "PA", "PERFIL", "PERFIS", "LATERAL", "LATERAIS",
            "OBLIQUA", "OBLIQUO", "OBLIQUAS", "OBLIQUOS", "OBLIGUA", "OBLIGUO",
            "OBLIQUE", "OBLIQUEA", "OBLIQUEO", "OBLIQUEAS", "OBLIQUEOS",
            "AXIAL", "AXIAIS", "TO", "HIRTZ", "HIRTS", "CALDWELL", "WATERS", "BRETTON",
            "ZANCA", "Y", "CARGA", "INSPIRACAO", "EXPIRACAO", "BOCA", "ABERTA", "FECHADA",
            "DINAMICA", "FLEXAO", "EXTENSAO", "ROTACAO", "POSICAO", "POSICOES",
            "P", "DETALHE", "LOCALIZADA", "DECUBITO", "ORTOSTATISMO", "TANGENCIAL",
            "AXILAR", "CORONAL", "SAGITAL", "TRANSVERSAL", "FN", "MN");

    /** Modalidades de exame: se os dois lados tiverem modalidades diferentes, não são o mesmo exame. */
    private static final Set<String> MODALIDADES = Set.of(
            "RADIOGRAFIA", "TOMOGRAFIA", "RESSONANCIA", "ULTRASSONOGRAFIA",
            "MAMOGRAFIA", "DENSITOMETRIA", "CINTILOGRAFIA", "ENDOSCOPIA",
            "COLONOSCOPIA", "ELETROCARDIOGRAMA", "ECOCARDIOGRAMA");

    /** Partes do corpo e estruturas usadas para segmentar palavras coladas. */
    private static final Set<String> PARTES = Set.of(
            "TORAX", "TORACICA", "TORACICO", "TORACO", "LOMBAR", "LOMBO", "LOMBOSACRA",
            "LOMBOSSACRA", "SACRA", "SACRO", "CERVICAL", "DORSAL", "SACROCOCCIGEA", "COCCIGEA",
            "JOELHO", "JOELHOS", "PATELA", "OMBRO", "OMBROS", "ESCAPULA", "SCAPULA", "MAO", "MAOS",
            "PUNHO", "PUNHOS", "DEDO", "DEDOS", "PE", "PES", "CALCANEO", "CALCANEOS",
            "CRANIO", "FACE", "SEIOS", "CAVUM", "BACIA", "PELVE", "FEMUR", "FEMURES",
            "PERNA", "PERNAS", "COTOVELO", "COTOVELOS", "BRACO", "BRACOS", "ANTEBRACO",
            "CLAVICULA", "COXA", "COXAS", "QUADRIL", "QUADRIS", "COXOFEMORAL", "TORNOZELO",
            "TORNOZELOS", "TIBIA", "TIBIO", "TARSICA", "TARSICO", "ABDOME", "ABDOMEN",
            "ABDOMINAL", "MASTOIDE", "ROCHEDOS", "MAXILAR", "MAXILLA", "MANDIBULA", "SELA",
            "TURSICA", "TURCA", "PANORAMICA", "ORBITA", "NASO", "ESTERNO", "COSTELA",
            "COSTELAS", "UMERO", "UMERAL", "ACROMIO", "CLAVICULAR", "ISQUIO", "PUBIS",
            "ILIACO", "COLUNA", "COL");

    /** Palavras de exames laboratoriais mais comuns (para palavras coladas). */
    private static final Set<String> LABORATORIO = Set.of(
            "HEMOGRAMA", "GLICEMIA", "GLICOSE", "COLESTEROL", "TRIGLICERIDEOS",
            "CREATININA", "UREIA", "HEMOGLOBINA", "HEMATOCRITO", "PLAQUETAS",
            "LEUCOCITOS", "TSH", "T4", "T3", "LIVRE", "PROTEINA", "REATIVA");

    private static final Set<String> LADOS = Set.of(
            "D", "E", "DIREITO", "DIREITA", "ESQUERDO", "ESQUERDA", "BILATERAL", "BILAT");

    /** Abreviações e sinônimos: chave → forma canônica (um ou mais tokens). */
    private static final Map<String, List<String>> EQUIVALENCIAS = Map.ofEntries(
            Map.entry("RX", List.of("RADIOGRAFIA")),
            Map.entry("RADIO", List.of("RADIOGRAFIA")),
            Map.entry("RAIO", List.of("RADIOGRAFIA")),
            Map.entry("US", List.of("ULTRASSONOGRAFIA")),
            Map.entry("USG", List.of("ULTRASSONOGRAFIA")),
            Map.entry("ECOGRAFIA", List.of("ULTRASSONOGRAFIA")),
            Map.entry("SONOGRAFIA", List.of("ULTRASSONOGRAFIA")),
            Map.entry("TC", List.of("TOMOGRAFIA")),
            Map.entry("TAC", List.of("TOMOGRAFIA")),
            Map.entry("CT", List.of("TOMOGRAFIA")),
            Map.entry("RM", List.of("RESSONANCIA")),
            Map.entry("RNM", List.of("RESSONANCIA")),
            Map.entry("ECG", List.of("ELETROCARDIOGRAMA")),
            Map.entry("EKG", List.of("ELETROCARDIOGRAMA")),
            Map.entry("GLIC", List.of("GLICEMIA")),
            Map.entry("GLICOSE", List.of("GLICEMIA")),
            Map.entry("HGT", List.of("GLICEMIA")),
            Map.entry("GJ", List.of("GLICEMIA")),
            Map.entry("HB", List.of("HEMOGLOBINA")),
            Map.entry("HT", List.of("HEMATOCRITO")),
            Map.entry("HTC", List.of("HEMATOCRITO")),
            Map.entry("T4L", List.of("T4", "LIVRE")),
            Map.entry("T3L", List.of("T3", "LIVRE")),
            Map.entry("EAS", List.of("URINA", "TIPO", "I")),
            Map.entry("URINANALISE", List.of("URINA", "TIPO", "I")),
            Map.entry("UROCULTURA", List.of("CULTURA", "URINA")),
            Map.entry("EDA", List.of("ENDOSCOPIA", "DIGESTIVA", "ALTA")),
            Map.entry("DEXA", List.of("DENSITOMETRIA", "OSSEA")),
            Map.entry("PCR", List.of("PROTEINA", "C", "REATIVA")),
            Map.entry("PSA", List.of("ANTIGENO", "PROSTATICO", "ESPECIFICO")),
            Map.entry("TGO", List.of("ASPARTATO", "AMINOTRANSFERASE")),
            Map.entry("AST", List.of("ASPARTATO", "AMINOTRANSFERASE")),
            Map.entry("TGP", List.of("ALANINA", "AMINOTRANSFERASE")),
            Map.entry("ALT", List.of("ALANINA", "AMINOTRANSFERASE")),
            Map.entry("PAPANICOLAU", List.of("CITOLOGIA", "ONCOTICA")),
            Map.entry("DIR", List.of("DIREITO")),
            Map.entry("ESQ", List.of("ESQUERDO")),
            Map.entry("BIL", List.of("BILATERAL")),
            Map.entry("COL", List.of("COLUNA")),
            Map.entry("TOR", List.of("TORAX")),
            Map.entry("TORAC", List.of("TORAX")),
            Map.entry("LOMB", List.of("LOMBAR")),
            Map.entry("CERV", List.of("CERVICAL")),
            Map.entry("FEMUR", List.of("COXA")),
            Map.entry("FEMORAL", List.of("COXA")),
            Map.entry("FEMURAL", List.of("COXA")),
            Map.entry("FEMORAIS", List.of("COXA")),
            Map.entry("FEMURAIS", List.of("COXA")),
            Map.entry("UMERO", List.of("BRACO")),
            Map.entry("ART", List.of("ARTICULACAO")),
            Map.entry("ARTIC", List.of("ARTICULACAO")),
            Map.entry("QUIRODACTILO", List.of("MAO")),
            Map.entry("PODODACTILO", List.of("PE")),
            Map.entry("OMOPLATA", List.of("ESCAPULA")),
            Map.entry("ADENOIDES", List.of("CAVUM")),
            Map.entry("COCCIX", List.of("COCCIGEA")),
            Map.entry("TIBIOTARSICA", List.of("TORNOZELO")),
            Map.entry("TIBIOTARSICO", List.of("TORNOZELO")),
            Map.entry("DORSOLOMBAR", List.of("LOMBAR")),
            Map.entry("SACROILIACA", List.of("SACRO", "ILIACA")),
            Map.entry("SACROILIACAS", List.of("SACRO", "ILIACA")),
            Map.entry("ULTRASSOM", List.of("ULTRASSONOGRAFIA")),
            Map.entry("CANAL", List.of("ENDODONTIA")));

    /** Formas canônicas de tokens que variam em gênero, número ou grafia. */
    private static final Map<String, String> CANONICOS = Map.ofEntries(
            Map.entry("TORACICA", "TORAX"),
            Map.entry("TORACICO", "TORAX"),
            Map.entry("TORACO", "TORAX"),
            Map.entry("ABDOMEN", "ABDOME"),
            Map.entry("ABDOMINAL", "ABDOME"),
            Map.entry("PELVE", "BACIA"),
            Map.entry("COXOFEMORAL", "QUADRIL"),
            Map.entry("TURSICA", "TURCA"),
            Map.entry("LOMBOSACRA", "LOMBAR"),
            Map.entry("LOMBOSSACRA", "LOMBAR"),
            Map.entry("MAXILLA", "MAXILAR"),
            Map.entry("HIRTS", "HIRTZ"),
            Map.entry("DIREITA", "DIREITO"),
            Map.entry("ESQUERDA", "ESQUERDO"),
            Map.entry("MAOS", "MAO"),
            Map.entry("PUNHOS", "PUNHO"),
            Map.entry("JOELHOS", "JOELHO"),
            Map.entry("OMBROS", "OMBRO"),
            Map.entry("PERNAS", "PERNA"),
            Map.entry("BRACOS", "BRACO"),
            Map.entry("COTOVELOS", "COTOVELO"),
            Map.entry("CALCANEOS", "CALCANEO"),
            Map.entry("TORNOZELOS", "TORNOZELO"),
            Map.entry("QUADRIS", "QUADRIL"),
            Map.entry("COXAS", "COXA"),
            Map.entry("DEDOS", "DEDO"),
            Map.entry("PES", "PE"),
            Map.entry("FEMURES", "FEMUR"),
            Map.entry("COSTELAS", "COSTELA"),
            Map.entry("TIBIO", "TORNOZELO"),
            Map.entry("TARSICA", "TORNOZELO"),
            Map.entry("TARSICO", "TORNOZELO"),
            Map.entry("ESCAPULO", "OMBRO"),
            Map.entry("ESCAPULA", "OMBRO"),
            Map.entry("SCAPULA", "OMBRO"),
            Map.entry("PATELA", "JOELHO"));

    /** Exames extraídos de "INFORMAÇÕES GERAIS.csv" (arquivo de recursos). */
    private static final List<String> EXAMES_CONHECIDOS = carregarExamesConhecidos();

    /** Dicionário usado para segmentar palavras coladas. */
    private static final Set<String> TERMOS = criarTermos();

    private SimilaridadeExame() {
    }

    /** Lista de exames conhecidos carregada do arquivo de recursos. */
    public static List<String> examesConhecidos() {
        return EXAMES_CONHECIDOS;
    }

    /**
     * Retorna a similaridade entre dois nomes de exames, de 0.0 a 1.0.
     */
    public static double calcular(String exame1, String exame2) {
        List<String> tokens1 = tokens(exame1);
        List<String> tokens2 = tokens(exame2);
        if (tokens1.isEmpty() || tokens2.isEmpty()) {
            return 0.0;
        }

        Set<String> modalidades1 = modalidades(tokens1);
        Set<String> modalidades2 = modalidades(tokens2);
        if (!modalidades1.isEmpty() && !modalidades2.isEmpty()
                && !intersecta(modalidades1, modalidades2)) {
            return 0.0;
        }

        List<String> restante1 = semModalidade(tokens1);
        List<String> restante2 = semModalidade(tokens2);
        if (restante1.isEmpty() && restante2.isEmpty()) {
            return 1.0;
        }
        if (restante1.isEmpty() || restante2.isEmpty()) {
            restante1 = new ArrayList<>(tokens1);
            restante2 = new ArrayList<>(tokens2);
        } else {
            restante1 = new ArrayList<>(restante1);
            restante2 = new ArrayList<>(restante2);
        }

        removerNumericosDeUmLado(restante1, restante2);
        removerLadosDeUmLado(restante1, restante2);
        removerColunaDeUmLado(restante1, restante2);
        if (restante1.isEmpty() || restante2.isEmpty()) {
            return 0.0;
        }
        if (restante1.equals(restante2)) {
            return 1.0;
        }

        double soma = parear(restante1, restante2);
        double cobertura = soma / Math.max(restante1.size(), restante2.size());
        double contencao = soma / Math.min(restante1.size(), restante2.size());
        return Math.min(1.0, arredondar(PESO_COBERTURA * cobertura + PESO_CONTENCAO * contencao));
    }

    /** Indica se a similaridade atinge o limiar padrão (com tolerância para arredondamento). */
    public static boolean saoSimilares(String exame1, String exame2) {
        return saoSimilares(exame1, exame2, LIMIAR);
    }

    /** Indica se a similaridade atinge o limiar informado (0.0 a 1.0). */
    public static boolean saoSimilares(String exame1, String exame2, double limiar) {
        if (limiar <= 0.0 || limiar > 1.0) {
            throw new IllegalArgumentException("O limiar de semelhança de exames deve estar entre 0 e 1.");
        }
        return calcular(exame1, exame2) + 1e-9 >= limiar;
    }

    /**
     * Chave canônica do exame: tokens normalizados, sem incidências, qualificadores
     * ou ordem das palavras. Dois exames com a mesma chave são o mesmo procedimento.
     */
    public static String canonico(String exame) {
        List<String> tokens = tokens(exame);
        if (tokens.isEmpty()) {
            return NormalizadorNome.normalizar(exame);
        }
        return String.join(" ", new TreeSet<>(tokens));
    }

    private static List<String> tokens(String exame) {
        String texto = substituicoes(NormalizadorNome.normalizar(exame));
        if (texto.isEmpty()) {
            return List.of();
        }
        List<String> brutos = new ArrayList<>();
        for (String bruto : texto.split(" ")) {
            if (!bruto.isBlank()) {
                brutos.add(bruto);
            }
        }

        List<String> saida = new ArrayList<>();
        Map<String, List<String>> cache = new LinkedHashMap<>();
        for (int ri = 0; ri < brutos.size(); ri++) {
            String bruto = brutos.get(ri);
            List<String> pecas = segmentar(bruto, cache);
            for (int pi = 0; pi < pecas.size(); pi++) {
                String peca = pecas.get(pi);
                if (peca.equals("D") || peca.equals("E")) {
                    if (ehLado(bruto, pecas, pi, ri, brutos)) {
                        saida.add(peca.equals("D") ? "DIREITO" : "ESQUERDO");
                    }
                    continue;
                }
                if (ehIncidencia(peca)) {
                    continue;
                }
                if (peca.equals("COM") || peca.equals("SEM")) {
                    String proximo = proximoSignificativo(pecas, pi, brutos, ri, cache);
                    if (proximo != null && !ehIncidencia(proximo)) {
                        saida.add(peca);
                    }
                    continue;
                }
                if (peca.equals("C")) {
                    // "C/ OBLIQUAS" (com oblíquas), mas mantém "HEPATITE C" e "PROTEINA C REATIVA".
                    String proximo = proximoSignificativo(pecas, pi, brutos, ri, cache);
                    if (proximo == null || !ehIncidencia(proximo)) {
                        saida.add(peca);
                    }
                    continue;
                }
                if (ehIgnorada(peca)) {
                    continue;
                }
                for (String expandido : equivalentes(peca)) {
                    if (!expandido.isBlank() && !ehIgnorada(expandido)) {
                        saida.add(expandido);
                    }
                }
            }
        }

        List<String> canonicos = new ArrayList<>();
        for (String token : saida) {
            String canonico = CANONICOS.getOrDefault(token, token);
            canonico = corrigirLado(canonico);
            if (!canonicos.contains(canonico)) {
                canonicos.add(canonico);
            }
        }
        colapsarColunaLombar(canonicos);
        return List.copyOf(canonicos);
    }

    private static List<String> equivalentes(String peca) {
        String singular = singularizar(peca);
        List<String> mapeado = EQUIVALENCIAS.get(singular);
        return mapeado != null ? mapeado : List.of(singular);
    }

    /** Reduz plurais simples quando a forma singular é conhecida ("RADIOGRAFIAS", "MAOS"). */
    private static String singularizar(String peca) {
        if (peca.length() > 3 && peca.endsWith("S")) {
            String semS = peca.substring(0, peca.length() - 1);
            if (EQUIVALENCIAS.containsKey(semS) || TERMOS.contains(semS)
                    || CANONICOS.containsKey(semS)) {
                return semS;
            }
        }
        return peca;
    }

    /** Junta "LOMBO" + "SACRA" (de LOMBO-SACRA) e variantes em "LOMBAR". */
    private static void colapsarColunaLombar(List<String> tokens) {
        if (tokens.remove("LOMBO") && tokens.contains("SACRA")) {
            tokens.remove("SACRA");
            if (!tokens.contains("LOMBAR")) {
                tokens.add("LOMBAR");
            }
        }
    }

    private static List<String> segmentar(String bruto, Map<String, List<String>> cache) {
        List<String> emCache = cache.get(bruto);
        if (emCache != null) {
            return emCache;
        }
        List<String> resultado;
        if (termoValido(bruto)) {
            resultado = List.of(bruto);
        } else {
            resultado = segmentarDe(bruto);
            if (resultado == null) {
                resultado = List.of(bruto);
            }
        }
        cache.put(bruto, resultado);
        return resultado;
    }

    private static List<String> segmentarDe(String texto) {
        int tamanho = texto.length();
        Segmentacao[] melhor = new Segmentacao[tamanho + 1];
        melhor[tamanho] = new Segmentacao(0, List.of());

        for (int pos = tamanho - 1; pos >= 0; pos--) {
            Segmentacao escolhida = null;
            for (int fim = tamanho; fim > pos; fim--) {
                String pedaco = texto.substring(pos, fim);
                if (!termoValido(pedaco) || melhor[fim] == null) {
                    continue;
                }
                Segmentacao resto = melhor[fim];
                List<String> pecas = new ArrayList<>(resto.pecas().size() + 1);
                pecas.add(pedaco);
                pecas.addAll(resto.pecas());
                Segmentacao candidata = new Segmentacao(
                        resto.ignoradas() + (ehIgnoradaOuIncidencia(pedaco) ? 1 : 0), pecas);
                if (escolhida == null || candidata.melhorQue(escolhida)) {
                    escolhida = candidata;
                }
            }
            melhor[pos] = escolhida;
        }

        return melhor[0] == null ? null : melhor[0].pecas();
    }

    private static boolean termoValido(String pedaco) {
        if (!TERMOS.contains(pedaco)) {
            return false;
        }
        return pedaco.length() >= 2 || "DEPXY".contains(pedaco);
    }

    private static boolean ehLado(String bruto, List<String> pecas, int indice,
                                  int indiceBruto, List<String> brutos) {
        if (bruto.length() > 1) {
            // Veio colado a uma incidência ou parte do corpo: "EAP", "DPerfil".
            return true;
        }
        if (indiceBruto == brutos.size() - 1 && indice == pecas.size() - 1) {
            // "Joelho E", "Ombro D".
            return true;
        }
        String proximo = proximaPeca(pecas, indice, brutos, indiceBruto);
        if (proximo == null) {
            return true;
        }
        if (!ehIncidencia(proximo) && !ehContagem(proximo)) {
            return false; // conjunção: "MAO E PUNHO"
        }
        String anterior = pecaAnterior(pecas, indice, brutos, indiceBruto);
        return anterior == null || !ehIncidencia(anterior);
    }

    private static String proximaPeca(List<String> pecas, int indice,
                                      List<String> brutos, int indiceBruto) {
        if (indice + 1 < pecas.size()) {
            return pecas.get(indice + 1);
        }
        if (indiceBruto + 1 < brutos.size()) {
            return brutos.get(indiceBruto + 1);
        }
        return null;
    }

    private static String pecaAnterior(List<String> pecas, int indice,
                                       List<String> brutos, int indiceBruto) {
        if (indice > 0) {
            return pecas.get(indice - 1);
        }
        if (indiceBruto > 0) {
            return brutos.get(indiceBruto - 1);
        }
        return null;
    }

    private static String proximoSignificativo(List<String> pecas, int indice,
                                               List<String> brutos, int indiceBruto,
                                               Map<String, List<String>> cache) {
        for (int i = indice + 1; i < pecas.size(); i++) {
            String peca = pecas.get(i);
            if (!ehIgnorada(peca)) {
                return peca;
            }
        }
        for (int i = indiceBruto + 1; i < brutos.size(); i++) {
            for (String peca : segmentar(brutos.get(i), cache)) {
                if (!ehIgnorada(peca)) {
                    return peca;
                }
            }
        }
        return null;
    }

    private static boolean ehIncidencia(String peca) {
        return INCIDENCIAS.contains(peca) || ehContagem(peca) || ehNumero(peca);
    }

    private static boolean ehContagem(String peca) {
        return peca.matches("\\d+P");
    }

    private static boolean ehNumero(String peca) {
        return peca.matches("\\d+");
    }

    private static boolean ehIgnoradaOuIncidencia(String peca) {
        return ehIgnorada(peca) || ehIncidencia(peca);
    }

    /** Palavras ignoradas, inclusive variações com erro de digitação de qualificadores. */
    private static boolean ehIgnorada(String peca) {
        if (PALAVRAS_IGNORADAS.contains(peca)) {
            return true;
        }
        if (peca.length() < 5) {
            return false;
        }
        for (String qualificador : QUALIFICADORES) {
            if (Math.abs(qualificador.length() - peca.length()) > 2) {
                continue;
            }
            double similaridade = Math.max(
                    Similaridade.jaroWinkler(peca, qualificador),
                    Similaridade.levenshteinNormalizada(peca, qualificador));
            if (similaridade >= LIMIAR_TOKEN) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> modalidades(List<String> tokens) {
        Set<String> encontradas = new HashSet<>();
        for (String token : tokens) {
            if (MODALIDADES.contains(token)) {
                encontradas.add(token);
            }
        }
        return encontradas;
    }

    private static List<String> semModalidade(List<String> tokens) {
        List<String> restante = new ArrayList<>();
        for (String token : tokens) {
            if (!MODALIDADES.contains(token)) {
                restante.add(token);
            }
        }
        return restante;
    }

    private static boolean intersecta(Set<String> a, Set<String> b) {
        for (String valor : a) {
            if (b.contains(valor)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Quando só um lado tem um token numérico (por exemplo, "8H" ou "25" em
     * "25 HIDROXI VITAMINA D"), ele é tratado como qualificador e descartado.
     * Se os dois lados têm números, eles continuam valendo (8H ≠ 12H).
     */
    private static void removerNumericosDeUmLado(List<String> primeiro, List<String> segundo) {
        boolean tem1 = temDigito(primeiro);
        boolean tem2 = temDigito(segundo);
        if (tem1 == tem2) {
            return;
        }
        List<String> alvo = tem1 ? primeiro : segundo;
        List<String> filtrado = new ArrayList<>();
        for (String token : alvo) {
            if (!temDigito(token)) {
                filtrado.add(token);
            }
        }
        if (!filtrado.isEmpty()) {
            alvo.clear();
            alvo.addAll(filtrado);
        }
    }

    /**
     * Quando só um lado informa o lado do exame (direito/esquerdo/bilateral), ele é
     * tratado como não informado. Se os dois lados informam, precisam coincidir.
     */
    private static void removerLadosDeUmLado(List<String> primeiro, List<String> segundo) {
        boolean tem1 = temLado(primeiro);
        boolean tem2 = temLado(segundo);
        if (tem1 == tem2) {
            return;
        }
        List<String> alvo = tem1 ? primeiro : segundo;
        List<String> filtrado = new ArrayList<>();
        for (String token : alvo) {
            if (!ehLadoToken(token)) {
                filtrado.add(token);
            }
        }
        if (!filtrado.isEmpty()) {
            alvo.clear();
            alvo.addAll(filtrado);
        }
    }

    private static boolean temLado(List<String> tokens) {
        for (String token : tokens) {
            if (ehLadoToken(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean ehLadoToken(String token) {
        return token.equals("DIREITO") || token.equals("ESQUERDO") || token.equals("BILATERAL");
    }

    /**
     * "COLUNA CERVICAL" e "CERVICAL" são o mesmo exame; o mesmo vale para lombar/dorsal.
     * Para tórax isso não se aplica, pois "TORAX" também é o exame de tórax.
     */
    private static void removerColunaDeUmLado(List<String> primeiro, List<String> segundo) {
        boolean tem1 = primeiro.contains("COLUNA");
        boolean tem2 = segundo.contains("COLUNA");
        if (tem1 == tem2) {
            return;
        }
        List<String> alvo = tem1 ? primeiro : segundo;
        List<String> outro = tem1 ? segundo : primeiro;
        boolean outraRegiao = outro.contains("CERVICAL") || outro.contains("LOMBAR")
                || outro.contains("DORSAL");
        if (outraRegiao) {
            alvo.remove("COLUNA");
        }
    }

    /** Corrige grafias próximas de direito/esquerdo (ex.: "DIRETO"). */
    private static String corrigirLado(String token) {
        if (ehLadoToken(token)) {
            return token;
        }
        if (token.length() >= 5 && token.startsWith("DIR")
                && similaridadeCaracteres(token, "DIREITO") >= LIMIAR_TOKEN) {
            return "DIREITO";
        }
        if (token.length() >= 5 && token.startsWith("ESQ")
                && similaridadeCaracteres(token, "ESQUERDO") >= LIMIAR_TOKEN) {
            return "ESQUERDO";
        }
        return token;
    }

    private static double similaridadeCaracteres(String a, String b) {
        return Math.max(Similaridade.jaroWinkler(a, b), Similaridade.levenshteinNormalizada(a, b));
    }

    private static boolean temDigito(List<String> tokens) {
        for (String token : tokens) {
            if (temDigito(token)) {
                return true;
            }
        }
        return false;
    }

    private static double parear(List<String> tokens1, List<String> tokens2) {
        List<ParToken> candidatos = new ArrayList<>();
        for (int i = 0; i < tokens1.size(); i++) {
            for (int j = 0; j < tokens2.size(); j++) {
                double similaridade = similaridadeToken(tokens1.get(i), tokens2.get(j));
                if (similaridade > 0.0) {
                    candidatos.add(new ParToken(i, j, similaridade));
                }
            }
        }
        candidatos.sort((a, b) -> {
            int comparacao = Double.compare(b.similaridade(), a.similaridade());
            if (comparacao != 0) {
                return comparacao;
            }
            comparacao = Integer.compare(a.indice1(), b.indice1());
            return comparacao != 0 ? comparacao : Integer.compare(a.indice2(), b.indice2());
        });

        Set<Integer> usados1 = new HashSet<>();
        Set<Integer> usados2 = new HashSet<>();
        double soma = 0.0;
        for (ParToken candidato : candidatos) {
            if (usados1.contains(candidato.indice1()) || usados2.contains(candidato.indice2())) {
                continue;
            }
            usados1.add(candidato.indice1());
            usados2.add(candidato.indice2());
            soma += candidato.similaridade();
        }
        return soma;
    }

    private static double similaridadeToken(String token1, String token2) {
        if (token1.equals(token2)) {
            return 1.0;
        }

        boolean digito1 = temDigito(token1);
        boolean digito2 = temDigito(token2);
        if (digito1 != digito2) {
            return 0.0;
        }

        int menor = Math.min(token1.length(), token2.length());
        if (digito1) {
            boolean prefixoCurto = menor >= 2
                    && (token1.startsWith(token2) || token2.startsWith(token1));
            return prefixoCurto ? PESO_PREFIXO : 0.0;
        }
        if (menor >= 4 && (token1.startsWith(token2) || token2.startsWith(token1))) {
            return PESO_PREFIXO;
        }
        if (menor < 4) {
            return 0.0;
        }

        double similaridade = Math.max(
                Similaridade.jaroWinkler(token1, token2),
                Similaridade.levenshteinNormalizada(token1, token2));
        return similaridade >= LIMIAR_TOKEN ? similaridade : 0.0;
    }

    private static boolean temDigito(String token) {
        for (int i = 0; i < token.length(); i++) {
            if (Character.isDigit(token.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    /** Formas equivalentes que envolvem mais de uma palavra. */
    private static String substituicoes(String texto) {
        return texto
                .replace("TIBIO TARSICA", "TORNOZELO")
                .replace("TIBIO TARSICO", "TORNOZELO")
                .replace("ESCAPULO UMERAL", "OMBRO")
                .replace("COXO FEMORAL", "QUADRIL")
                .replace("DORSO LOMBAR", "LOMBAR")
                .replace("LOMBO SACRA", "LOMBAR")
                .replace("SACRO COCCIGEA", "SACROCOCCIGEA");
    }

    private static Set<String> criarTermos() {
        Set<String> termos = new HashSet<>();
        termos.addAll(PARTES);
        termos.addAll(INCIDENCIAS);
        termos.addAll(PALAVRAS_IGNORADAS);
        termos.addAll(MODALIDADES);
        termos.addAll(LABORATORIO);
        termos.addAll(LADOS);
        termos.addAll(EQUIVALENCIAS.keySet());
        termos.addAll(CANONICOS.keySet());
        for (String exame : EXAMES_CONHECIDOS) {
            for (String token : NormalizadorNome.normalizar(exame).split(" ")) {
                if (token.length() >= 3 && !token.matches("\\d+")
                        && !PALAVRAS_IGNORADAS.contains(token)
                        && !token.equals("COM") && !token.equals("SEM") && !token.equals("C")) {
                    termos.add(token);
                }
            }
        }
        return Set.copyOf(termos);
    }

    private static List<String> carregarExamesConhecidos() {
        InputStream entrada = SimilaridadeExame.class.getResourceAsStream("/exames/exames-conhecidos.txt");
        if (entrada == null) {
            return List.of();
        }
        List<String> exames = new ArrayList<>();
        try (BufferedReader leitor = new BufferedReader(
                new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                String limpa = linha.strip();
                if (limpa.isEmpty() || limpa.startsWith("#")) {
                    continue;
                }
                exames.add(limpa);
            }
        } catch (IOException e) {
            return List.of();
        }
        return List.copyOf(exames);
    }

    private static Set<String> uniao(Set<String>... conjuntos) {
        Set<String> uniao = new LinkedHashSet<>();
        for (Set<String> conjunto : conjuntos) {
            uniao.addAll(conjunto);
        }
        return Set.copyOf(uniao);
    }

    private static double arredondar(double valor) {
        return Math.round(valor * 10000.0) / 10000.0;
    }

    private record ParToken(int indice1, int indice2, double similaridade) {
    }

    private record Segmentacao(int ignoradas, List<String> pecas) {
        private boolean melhorQue(Segmentacao outra) {
            if (ignoradas != outra.ignoradas) {
                return ignoradas < outra.ignoradas;
            }
            return pecas.size() < outra.pecas.size();
        }
    }
}
