package org.example.pdf;

import org.example.texto.NormalizadorNome;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reconstrói as linhas e colunas de uma tabela a partir das palavras do OCR.
 *
 * <p>A primeira linha reconhecida como cabeçalho define as posições das colunas
 * (Paciente, Exame, Data, Categoria/Convênio e Valor). As linhas seguintes são
 * distribuídas pelas colunas de acordo com a posição horizontal das palavras.</p>
 */
public final class LeitorTabelaOcr {

    private static final Pattern DATA = Pattern.compile("\\d{1,2}/\\d{1,2}/\\d{2,4}");
    private static final Pattern PLANO_DX = Pattern.compile("[DO0]X", Pattern.CASE_INSENSITIVE);

    private LeitorTabelaOcr() {
    }

    public static List<Atendimento> extrair(List<PalavraOcr> palavras, int pagina, int larguraPagina) {        if (palavras.isEmpty()) {
            return List.of();
        }

        List<List<PalavraOcr>> linhas = agruparLinhas(palavras);
        Limites limites = null;
        int indiceCabecalho = -1;

        for (int i = 0; i < linhas.size(); i++) {
            Limites encontrados = limitesDoCabecalho(linhas.get(i), larguraPagina);
            if (encontrados != null) {
                limites = encontrados;
                indiceCabecalho = i;
                break;
            }
        }

        if (limites == null) {
            return List.of();
        }

        List<Atendimento> atendimentos = new ArrayList<>();
        for (int i = indiceCabecalho + 1; i < linhas.size(); i++) {
            List<PalavraOcr> linha = linhas.get(i);
            if (linha.isEmpty()) {
                continue;
            }

            Limites novoCabecalho = limitesDoCabecalho(linha, larguraPagina);
            if (novoCabecalho != null) {
                limites = novoCabecalho;
                continue;
            }

            String[] colunas = new String[5];
            for (int c = 0; c < colunas.length; c++) {
                colunas[c] = "";
            }
            for (PalavraOcr palavra : linha) {
                int coluna = limites.coluna(palavra.x());
                if (coluna >= 0 && coluna < colunas.length) {
                    colunas[coluna] = (colunas[coluna] + " " + palavra.texto()).strip();
                }
            }

            String paciente = limparNome(colunas[0]);
            String exame = limparTexto(colunas[1]);
            String data = encontrarData(colunas[2]);
            if (data == null) {
                data = encontrarData(colunas[0] + " " + colunas[1] + " " + colunas[3] + " " + colunas[4]);
            }
            if (paciente.isEmpty() || data == null) {
                continue;
            }

            String convenio = normalizarConvenio(colunas[3]);
            atendimentos.add(new Atendimento(
                    paciente, exame, convenio, data, "", "", "", pagina));
        }
        return atendimentos;
    }

    /** Junta as palavras em linhas de texto simples (usado quando não há tabela reconhecida). */
    public static List<String> linhasTexto(List<PalavraOcr> palavras) {
        List<String> linhas = new ArrayList<>();
        for (List<PalavraOcr> linha : agruparLinhas(palavras)) {
            StringBuilder texto = new StringBuilder();
            for (PalavraOcr palavra : linha) {
                if (texto.length() > 0) {
                    texto.append(' ');
                }
                texto.append(palavra.texto());
            }
            String limpa = texto.toString().strip();
            if (!limpa.isEmpty()) {
                linhas.add(limpa);
            }
        }
        return linhas;
    }

    private static List<List<PalavraOcr>> agruparLinhas(List<PalavraOcr> palavras) {        List<PalavraOcr> ordenadas = new ArrayList<>(palavras);
        ordenadas.sort(Comparator.comparingInt(PalavraOcr::centroY)
                .thenComparingInt(PalavraOcr::centroX));

        double alturaMedia = ordenadas.stream()
                .mapToInt(PalavraOcr::altura)
                .filter(altura -> altura > 0)
                .average()
                .orElse(10);
        int tolerancia = Math.max(8, (int) Math.round(alturaMedia * 0.75));

        List<List<PalavraOcr>> linhas = new ArrayList<>();
        for (PalavraOcr palavra : ordenadas) {
            List<PalavraOcr> ultima = linhas.isEmpty() ? null : linhas.get(linhas.size() - 1);
            if (ultima == null || Math.abs(palavra.centroY() - centroY(ultima)) > tolerancia) {
                List<PalavraOcr> nova = new ArrayList<>();
                nova.add(palavra);
                linhas.add(nova);
            } else {
                ultima.add(palavra);
            }
        }
        for (List<PalavraOcr> linha : linhas) {
            linha.sort(Comparator.comparingInt(PalavraOcr::x));
        }
        return linhas;
    }

    private static double centroY(List<PalavraOcr> linha) {
        return linha.stream().mapToInt(PalavraOcr::centroY).average().orElse(0);
    }

    private static Limites limitesDoCabecalho(List<PalavraOcr> linha, int larguraPagina) {
        int xPaciente = -1;
        int xExame = -1;
        int xData = -1;
        int xCategoria = -1;
        int xValor = -1;

        for (PalavraOcr palavra : linha) {
            String texto = NormalizadorNome.normalizar(palavra.texto());
            if (texto.contains("PACIENTE")) {
                xPaciente = palavra.x();
            } else if (texto.contains("EXAME")) {
                xExame = palavra.x();
            } else if (texto.contains("DATA")) {
                xData = palavra.x();
            } else if (texto.contains("CATEGORIA") || texto.contains("CONVENIO")
                    || texto.contains("PLANO")) {
                xCategoria = palavra.x();
            } else if (texto.contains("VALOR")) {
                xValor = palavra.x();
            }
        }

        boolean temCabecalho = xPaciente >= 0 && xExame >= 0 && xData >= 0
                && (xCategoria >= 0 || xValor >= 0);
        if (!temCabecalho) {
            return null;
        }

        int largura = Math.max(1, larguraPagina);
        int margem = Math.max(8, largura / 100);
        int b1 = xExame >= 0 ? Math.max(0, xExame - margem) : (int) (largura * 0.25);
        int b2 = xData >= 0 ? Math.max(b1 + 1, xData - margem) : (int) (largura * 0.54);
        int b3 = xCategoria >= 0 ? Math.max(b2 + 1, xCategoria - margem) : (int) (largura * 0.70);
        int b4 = xValor >= 0 ? Math.max(b3 + 1, xValor - margem) : (int) (largura * 0.83);
        return new Limites(b1, b2, b3, b4);
    }

    private static String encontrarData(String texto) {
        Matcher matcher = DATA.matcher(texto == null ? "" : texto);
        return matcher.find() ? matcher.group() : null;
    }

    private static String normalizarConvenio(String texto) {
        String limpo = limparTexto(texto);
        if (limpo.isEmpty()) {
            return "";
        }
        String maiusculo = limpo.toUpperCase();
        if (PLANO_DX.matcher(maiusculo).matches()) {
            return "DX";
        }
        return maiusculo;
    }

    private static String limparNome(String texto) {
        String limpo = limparTexto(texto)
                .replaceAll("^[^\\p{L}]+", "")
                .replaceAll("[^\\p{L}]+$", "")
                .strip();
        return limpo.replaceAll("\\s+", " ");
    }

    private static String limparTexto(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("\uFFFD", " ")
                .replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", " ")
                .replaceAll("\\s+", " ")
                .strip();
    }

    private record Limites(int pacienteExame, int exameData, int dataCategoria, int categoriaValor) {

        private int coluna(int x) {
            if (x < pacienteExame) {
                return 0;
            }
            if (x < exameData) {
                return 1;
            }
            if (x < dataCategoria) {
                return 2;
            }
            if (x < categoriaValor) {
                return 3;
            }
            return 4;
        }
    }
}
