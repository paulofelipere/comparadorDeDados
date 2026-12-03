package org.example.relatorio;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.comparacao.ComparacaoMultipla;
import org.example.comparacao.ConferenciaExame;
import org.example.comparacao.ConferenciaExames;
import org.example.comparacao.ConsolidadoNomes;
import org.example.comparacao.ConvenioPaciente;
import org.example.comparacao.CoresExames;
import org.example.comparacao.Datas;
import org.example.comparacao.Duplicado;
import org.example.comparacao.NomeIgual;
import org.example.comparacao.ParSemelhante;
import org.example.comparacao.ResultadoComparacao;
import org.example.comparacao.SituacaoNome;
import org.example.excecao.LeituraException;
import org.example.excel.EstilosPlanilha;
import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Exporta o resultado da comparação para XLSX, CSV, HTML ou texto simples.
 * O formato é escolhido pela extensão do arquivo de destino.
 */
public final class ExportadorRelatorio {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private ExportadorRelatorio() {
    }

    public static void exportar(ComparacaoMultipla comparacao, Path destino) {
        exportar(comparacao, destino, ConferenciaExames.LIMIAR_EXAME);
    }

    public static void exportar(ComparacaoMultipla comparacao, Path destino, double limiarExames) {
        exportar(comparacao, destino, limiarExames, secoesPadrao());
    }

    private static Set<SecaoRelatorio> secoesPadrao() {
        EnumSet<SecaoRelatorio> secoes = EnumSet.allOf(SecaoRelatorio.class);
        secoes.remove(SecaoRelatorio.RESULTADO_FINAL);
        return secoes;
    }

    public static void exportar(ComparacaoMultipla comparacao, Path destino, double limiarExames,
                                Set<SecaoRelatorio> secoes) {
        exportar(comparacao, destino, limiarExames, secoes, null, Map.of());
    }

    public static void exportar(ComparacaoMultipla comparacao, Path destino, double limiarExames,
                                Set<SecaoRelatorio> secoes, ConsolidadoNomes consolidado,
                                Map<SecaoRelatorio, String> rotulos) {
        Set<SecaoRelatorio> efetivas = secoes == null || secoes.isEmpty()
                ? secoesPadrao()
                : EnumSet.copyOf(secoes);
        if (consolidado == null) {
            efetivas.remove(SecaoRelatorio.CONSOLIDADO);
        }
        if (efetivas.isEmpty()) {
            efetivas.add(SecaoRelatorio.RESUMO);
        }
        Map<SecaoRelatorio, String> nomes = rotulos == null ? Map.of() : Map.copyOf(rotulos);
        try {
            Path pai = destino.toAbsolutePath().getParent();
            if (pai != null) {
                Files.createDirectories(pai);
            }

            String nome = destino.getFileName().toString().toLowerCase(Locale.ROOT);
            if (nome.endsWith(".xlsx")) {
                exportarXlsx(comparacao, destino, limiarExames, efetivas, consolidado, nomes);
            } else if (nome.endsWith(".csv")) {
                exportarCsv(filtrar(comparacao, efetivas), destino, efetivas, consolidado);
            } else if (nome.endsWith(".html") || nome.endsWith(".htm")) {
                Files.writeString(destino,
                        gerarHtml(comparacao, limiarExames, efetivas, consolidado, nomes),
                        StandardCharsets.UTF_8);
            } else {
                exportarTexto(comparacao, destino, efetivas, consolidado);
            }
        } catch (IOException e) {
            throw new LeituraException("Não foi possível salvar o relatório em '" + destino + "': "
                    + e.getMessage(), e);
        }
    }

    /**
     * Cria uma visão com apenas as listas das seções escolhidas, usada no CSV.
     * Os dados de convênios são mantidos também quando a seção Convênios está
     * selecionada, pois são derivados dos nomes iguais e exclusivos.
     */
    private static ComparacaoMultipla filtrar(ComparacaoMultipla comparacao,
                                              Set<SecaoRelatorio> secoes) {
        return filtrar(comparacao, secoes, true);
    }

    private static ComparacaoMultipla filtrar(ComparacaoMultipla comparacao,
                                              Set<SecaoRelatorio> secoes,
                                              boolean incluirDadosConvenios) {
        boolean convenios = incluirDadosConvenios
                && secoes.contains(SecaoRelatorio.CONVENIOS);
        List<ResultadoComparacao> resultados = new ArrayList<>(comparacao.resultados().size());
        for (ResultadoComparacao resultado : comparacao.resultados()) {
            resultados.add(new ResultadoComparacao(
                    resultado.origem1(),
                    resultado.origem2(),
                    secoes.contains(SecaoRelatorio.IGUAIS) || convenios
                            ? resultado.iguais() : List.of(),
                    secoes.contains(SecaoRelatorio.SOMENTE1) || convenios
                            ? resultado.somente1() : List.of(),
                    secoes.contains(SecaoRelatorio.SOMENTE2) || convenios
                            ? resultado.somente2() : List.of(),
                    secoes.contains(SecaoRelatorio.SEMELHANTES)
                            ? resultado.semelhantes() : List.of(),
                    secoes.contains(SecaoRelatorio.DUPLICADOS)
                            ? resultado.duplicados1() : List.of(),
                    secoes.contains(SecaoRelatorio.DUPLICADOS)
                            ? resultado.duplicados2() : List.of()));
        }
        return new ComparacaoMultipla(resultados, comparacao.avisos(), comparacao.rotulos());
    }

    private static void exportarTexto(ComparacaoMultipla comparacao, Path destino,
                                      Set<SecaoRelatorio> secoes,
                                      ConsolidadoNomes consolidado) throws IOException {
        try (PrintStream saida = new PrintStream(Files.newOutputStream(destino), true, StandardCharsets.UTF_8)) {
            RelatorioConsole.imprimir(filtrar(comparacao, secoes, false), saida, false);
            if (secoes.contains(SecaoRelatorio.CONVENIOS)) {
                imprimirConveniosTexto(comparacao, saida);
            }
            if (secoes.contains(SecaoRelatorio.CONSOLIDADO) && consolidado != null) {
                saida.println();
                saida.println("=".repeat(64));
                saida.println(" CONSOLIDADO");
                saida.println("=".repeat(64));
                for (ConsolidadoNomes.Linha linha : consolidado.linhas()) {
                    saida.println("  " + linha.nome());
                    saida.println("    Exames: " + (linha.exames().isEmpty()
                            ? "—" : String.join("; ", linha.exames())));
                    for (int i = 0; i < consolidado.origens(); i++) {
                        saida.println("    Convênio " + (i + 1) + ": "
                                + textoOuTraco(linha.conveniosPorOrigem().get(i)));
                    }
                    for (int indice : consolidado.origensComData()) {
                        saida.println("    Data " + (indice + 1) + ": "
                                + textoOuTraco(linha.datasPorOrigem().get(indice)));
                    }
                }
            }
            if (secoes.contains(SecaoRelatorio.RESULTADO_FINAL)) {
                saida.println();
                saida.println("=".repeat(64));
                saida.println(" RESULTADO FINAL");
                saida.println("=".repeat(64));
                for (ResultadoComparacao resultado : comparacao.resultados()) {
                    for (Object[] linha : linhasResultadoFinal(resultado)) {
                        saida.println("  " + linha[0] + " | " + linha[1]
                                + " | " + linha[2] + " | " + linha[3]
                                + " | " + linha[4] + " | " + linha[5]
                                + " | " + linha[6] + " | " + linha[7]
                                + " | " + linha[8] + " | " + linha[9]);
                    }
                }
            }
        }
    }

    private static void imprimirConveniosTexto(ComparacaoMultipla comparacao,
                                                PrintStream saida) {
        boolean multipla = !comparacao.unica();
        saida.println();
        saida.println("=".repeat(64));
        saida.println(" CONVÊNIOS DOS PACIENTES");
        saida.println("=".repeat(64));
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            if (multipla) {
                saida.println(" Comparação: " + comparacao.rotulo(i));
            }
            if (!resultado.conveniosComparaveis()) {
                saida.println("  Não disponível: um dos arquivos não possui coluna de convênio.");
                saida.println();
                continue;
            }
            List<ConvenioPaciente> convenios = ConvenioPaciente.comparar(resultado);
            if (convenios.isEmpty()) {
                saida.println("  Nenhum paciente.");
            } else {
                for (ConvenioPaciente convenio : convenios) {
                    saida.println("  " + convenio.nome());
                    saida.println("    Exames 1: " + convenio.exames1Texto());
                    saida.println("    Convênio 1: " + convenio.convenios1Texto());
                    saida.println("    Exames 2: " + convenio.exames2Texto());
                    saida.println("    Convênio 2: " + convenio.convenios2Texto());
                }
            }
            saida.println();
        }
    }

    private static void exportarCsv(ComparacaoMultipla comparacao, Path destino,
                                    Set<SecaoRelatorio> secoes,
                                    ConsolidadoNomes consolidado) throws IOException {
        try (Writer escritor = new OutputStreamWriter(Files.newOutputStream(destino), StandardCharsets.UTF_8)) {
            // BOM para o Excel abrir o arquivo com acentos corretos.
            escritor.write('\uFEFF');
            try (CSVPrinter impressora = new CSVPrinter(escritor, CSVFormat.DEFAULT.builder()
                    .setHeader("tipo", "arquivo1", "aba_arquivo1", "nome_arquivo1", "linha_arquivo1",
                            "exames_arquivo1", "convenios_arquivo1",
                            "arquivo2", "aba_arquivo2", "nome_arquivo2", "linha_arquivo2",
                            "exames_arquivo2", "convenios_arquivo2", "similaridade", "data")
                    .build())) {

                for (ResultadoComparacao resultado : comparacao.resultados()) {
                    String nomeArquivo1 = nomeFonte(resultado.origem1());
                    String nomeArquivo2 = nomeFonte(resultado.origem2());
                    String aba1 = aba(resultado.origem1());
                    String aba2 = aba(resultado.origem2());

                    if (secoes.contains(SecaoRelatorio.IGUAIS)) {
                        for (NomeIgual igual : resultado.iguais()) {
                            registrar(impressora,
                                    igual.grafiaDiferente() ? "IGUAL_GRAFIA_DIFERENTE" : "IGUAL",
                                    nomeArquivo1, aba1, igual.nome1(), igual.linha1(),
                                    igual.exames1Texto(), igual.convenios1Texto(),
                                    nomeArquivo2, aba2, igual.nome2(), igual.linha2(),
                                    igual.exames2Texto(), igual.convenios2Texto(), "",
                                    Datas.comparacao(igual.datas1(), igual.datas2()));
                        }
                    }
                    if (secoes.contains(SecaoRelatorio.SOMENTE1)) {
                        for (RegistroNome registro : resultado.somente1()) {
                            registrar(impressora, "SOMENTE_ARQUIVO_1",
                                    nomeArquivo1, aba1, registro.original(), registro.linha(),
                                    registro.exame(), registro.convenio(),
                                    nomeArquivo2, aba2, "", "", "", "", "",
                                    registro.data());
                        }
                    }
                    if (secoes.contains(SecaoRelatorio.SOMENTE2)) {
                        for (RegistroNome registro : resultado.somente2()) {
                            registrar(impressora, "SOMENTE_ARQUIVO_2",
                                    nomeArquivo1, aba1, "", "", "", "",
                                    nomeArquivo2, aba2, registro.original(), registro.linha(),
                                    registro.exame(), registro.convenio(), "",
                                    registro.data());
                        }
                    }
                    if (secoes.contains(SecaoRelatorio.CONVENIOS)) {
                        for (ConvenioPaciente convenio : ConvenioPaciente.comparar(resultado)) {
                            registrar(impressora, "CONVENIO",
                                    nomeArquivo1, aba1, convenio.nome(), "",
                                    convenio.exames1Texto(), convenio.convenios1Texto(),
                                    nomeArquivo2, aba2, convenio.nome(), "",
                                    convenio.exames2Texto(), convenio.convenios2Texto(), "", "");
                        }
                    }
                    if (secoes.contains(SecaoRelatorio.SEMELHANTES)) {
                        for (ParSemelhante par : resultado.semelhantes()) {
                            registrar(impressora, "SEMELHANTE",
                                    nomeArquivo1, aba1, par.nome1(), par.linha1(),
                                    par.exames1Texto(), par.convenios1Texto(),
                                    nomeArquivo2, aba2, par.nome2(), par.linha2(),
                                    par.exames2Texto(), par.convenios2Texto(),
                                    String.format(Locale.ROOT, "%.3f", par.similaridade()),
                                    Datas.comparacao(par.datas1(), par.datas2()));
                        }
                    }
                    if (secoes.contains(SecaoRelatorio.DUPLICADOS)) {
                        for (Duplicado duplicado : resultado.duplicados1()) {
                            registrar(impressora, "DUPLICADO_ARQUIVO_1",
                                    nomeArquivo1, aba1, duplicado.nome(), linhas(duplicado),
                                    duplicado.exame(), duplicado.convenio(),
                                    nomeArquivo2, aba2, "", "", "", "", "",
                                    Datas.texto(duplicado.datas()));
                        }
                        for (Duplicado duplicado : resultado.duplicados2()) {
                            registrar(impressora, "DUPLICADO_ARQUIVO_2",
                                    nomeArquivo1, aba1, "", "", "", "",
                                    nomeArquivo2, aba2, duplicado.nome(), linhas(duplicado),
                                    duplicado.exame(), duplicado.convenio(), "",
                                    Datas.texto(duplicado.datas()));
                        }
                    }
                }

                if (secoes.contains(SecaoRelatorio.CONSOLIDADO) && consolidado != null) {
                    for (ConsolidadoNomes.Linha linha : consolidado.linhas()) {
                        registrar(impressora, "CONSOLIDADO", "", "", linha.nome(), "",
                                linha.exames().isEmpty() ? "" : String.join("; ", linha.exames()),
                                juntarValores(linha.conveniosPorOrigem()),
                                "", "", "", "", "", "",
                                juntarValores(linha.datasPorOrigem()));
                    }
                }
                if (secoes.contains(SecaoRelatorio.RESULTADO_FINAL)) {
                    for (ResultadoComparacao resultado : comparacao.resultados()) {
                        for (Object[] linha : linhasResultadoFinal(resultado)) {
                            registrar(impressora, linha[0], "", "", linha[1], linha[2],
                                    linha[3], linha[4], "", "", linha[5], linha[6],
                                    linha[7], linha[8], "", linha[9]);
                        }
                    }
                }
            }
        }
    }

    private static String juntarValores(List<String> valores) {
        return String.join("; ", valores.stream()
                .filter(valor -> valor != null && !valor.isBlank())
                .toList());
    }

    /**
     * Evita injeção de fórmulas no CSV quando o arquivo é aberto no Excel/LibreOffice.
     * Células que começam com caracteres de fórmula recebem um apóstrofo.
     */
    private static String seguroCsv(Object valor) {
        String texto = valor == null ? "" : String.valueOf(valor);
        if (texto.isEmpty()) {
            return texto;
        }
        char primeiro = texto.charAt(0);
        if (primeiro == '\t' || primeiro == '\r' || primeiro == '\n') {
            return "'" + texto;
        }
        String semEspacos = texto.stripLeading();
        if (!semEspacos.isEmpty()) {
            char inicio = semEspacos.charAt(0);
            if (inicio == '=' || inicio == '+' || inicio == '-' || inicio == '@') {
                return "'" + texto;
            }
        }
        return texto;
    }

    private static void registrar(CSVPrinter impressora, Object... valores) throws IOException {
        List<String> linha = new ArrayList<>(valores.length);
        for (Object valor : valores) {
            linha.add(seguroCsv(valor));
        }
        impressora.printRecord(linha);
    }

    private static List<Object[]> linhasResultadoFinal(ResultadoComparacao resultado) {
        List<Object[]> linhas = new ArrayList<>();
        for (NomeIgual igual : resultado.iguais()) {
            String motivo = SituacaoNome.descrever(igual, resultado);
            if ("Idêntico".equals(motivo)) {
                continue;
            }
            linhas.add(new Object[]{motivo,
                    igual.nome1(), igual.linha1(), igual.exames1Texto(),
                    igual.convenios1Texto(),
                    igual.nome2(), igual.linha2(), igual.exames2Texto(),
                    igual.convenios2Texto(),
                    textoData(igual.datas1(), igual.datas2())});
        }
        for (RegistroNome registro : resultado.somente1()) {
            linhas.add(new Object[]{"Só no Resultado anterior",
                    registro.original(), registro.linha(), textoOuTraco(registro.exame()),
                    textoOuTraco(registro.convenio()),
                    "", "", "", "", Datas.ouTraco(registro.data())});
        }
        for (RegistroNome registro : resultado.somente2()) {
            linhas.add(new Object[]{"Só no novo arquivo",
                    "", "", "", "",
                    registro.original(), registro.linha(), textoOuTraco(registro.exame()),
                    textoOuTraco(registro.convenio()), Datas.ouTraco(registro.data())});
        }
        for (ParSemelhante par : resultado.semelhantes()) {
            linhas.add(new Object[]{
                    "Nome semelhante (" + String.format(PT_BR, "%.1f%%", par.similaridade() * 100) + ")",
                    par.nome1(), par.linha1(), par.exames1Texto(), par.convenios1Texto(),
                    par.nome2(), par.linha2(), par.exames2Texto(), par.convenios2Texto(),
                    textoData(par.datas1(), par.datas2())});
        }
        for (Duplicado duplicado : resultado.duplicados1()) {
            linhas.add(new Object[]{
                    "Duplicado no Resultado anterior (linhas " + linhas(duplicado) + ")",
                    duplicado.nome(), "", textoOuTraco(duplicado.exame()),
                    textoOuTraco(duplicado.convenio()),
                    "", "", "", "", Datas.ouTraco(duplicado.datas())});
        }
        for (Duplicado duplicado : resultado.duplicados2()) {
            linhas.add(new Object[]{
                    "Duplicado no novo arquivo (linhas " + linhas(duplicado) + ")",
                    "", "", "", "",
                    duplicado.nome(), "", textoOuTraco(duplicado.exame()),
                    textoOuTraco(duplicado.convenio()), Datas.ouTraco(duplicado.datas())});
        }
        return linhas;
    }

    private static void exportarXlsx(ComparacaoMultipla comparacao, Path destino,
                                     double limiarExames, Set<SecaoRelatorio> secoes,
                                     ConsolidadoNomes consolidado,
                                     Map<SecaoRelatorio, String> rotulos)
            throws IOException {
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            boolean multipla = !comparacao.unica();
            CellStyle cabecalho = estiloCabecalho(livro);
            if (secoes.contains(SecaoRelatorio.RESUMO)) {
                criarResumo(livro, comparacao, cabecalho);
            }
            if (secoes.contains(SecaoRelatorio.IGUAIS)) {
                criarAbaIguais(livro, comparacao, multipla, cabecalho);
            }
            if (secoes.contains(SecaoRelatorio.CONFERENCIA)) {
                criarAbaConferencia(livro, comparacao, multipla, limiarExames, cabecalho,
                        nomeAba(rotulo(rotulos, SecaoRelatorio.CONFERENCIA)));
            }
            if (secoes.contains(SecaoRelatorio.CONVENIOS)) {
                criarAbaConvenios(livro, comparacao, multipla, cabecalho);
            }
            if (secoes.contains(SecaoRelatorio.SOMENTE1)) {
                criarAbaSomente(livro, comparacao, multipla, true, cabecalho,
                        nomeAba(rotulo(rotulos, SecaoRelatorio.SOMENTE1)));
            }
            if (secoes.contains(SecaoRelatorio.SOMENTE2)) {
                criarAbaSomente(livro, comparacao, multipla, false, cabecalho,
                        nomeAba(rotulo(rotulos, SecaoRelatorio.SOMENTE2)));
            }
            if (secoes.contains(SecaoRelatorio.SEMELHANTES)) {
                criarAbaSemelhantes(livro, comparacao, multipla, cabecalho);
            }
            if (secoes.contains(SecaoRelatorio.DUPLICADOS)) {
                criarAbaDuplicados(livro, comparacao, multipla, cabecalho);
            }
            if (secoes.contains(SecaoRelatorio.CONSOLIDADO) && consolidado != null) {
                criarAbaConsolidado(livro, consolidado, cabecalho);
            }
            if (secoes.contains(SecaoRelatorio.RESULTADO_FINAL)) {
                criarAbaResultadoFinal(livro, comparacao, multipla, limiarExames, cabecalho,
                        nomeAba(rotulo(rotulos, SecaoRelatorio.RESULTADO_FINAL)));
            }
            EstilosPlanilha.aplicarBordasNasTabelas(livro);
            try (OutputStream saida = Files.newOutputStream(destino)) {
                livro.write(saida);
            }
        }
    }

    private static String rotulo(Map<SecaoRelatorio, String> rotulos, SecaoRelatorio secao) {
        String rotulo = rotulos.get(secao);
        return rotulo == null || rotulo.isBlank() ? secao.rotulo() : rotulo;
    }

    /** Nome de aba aceito pelo Excel (máximo 31 caracteres). */
    private static String nomeAba(String nome) {
        String limpo = nome.replaceAll("[\\\\/*?:\\[\\]]", " ").strip();
        if (limpo.isBlank()) {
            limpo = "Relatório";
        }
        if (limpo.length() > 31) {
            limpo = limpo.substring(0, 30).stripTrailing() + "…";
        }
        return limpo;
    }

    private static void criarResumo(Workbook livro, ComparacaoMultipla comparacao,
                                    CellStyle cabecalho) {
        Sheet aba = livro.createSheet("Resumo");
        int linha = 0;
        Row titulo = aba.createRow(linha++);
        Cell celula = titulo.createCell(0);
        celula.setCellValue("Comparação de nomes");
        celula.setCellStyle(estiloTitulo(livro));
        aba.createRow(linha++).createCell(0)
                .setCellValue("Gerado em " + DATA_HORA.format(LocalDateTime.now()));
        linha++;

        boolean unica = comparacao.unica();
        String nome1 = unica && !comparacao.resultados().isEmpty()
                ? nomeFonteColuna(comparacao.resultados().get(0).origem1())
                : "Arquivo 1";
        String nome2 = unica && !comparacao.resultados().isEmpty()
                ? nomeFonteColuna(comparacao.resultados().get(0).origem2())
                : "Arquivo 2";

        escreverCabecalho(aba, linha++, cabecalho,
                "Comparação", "Iguais", "Só em " + nome1, "Só em " + nome2,
                "Semelhantes", "Duplicados 1", "Duplicados 2", "Com diferenças");
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            Row item = aba.createRow(linha++);
            item.createCell(0).setCellValue(comparacao.rotulo(i));
            item.createCell(1).setCellValue(resultado.quantidadeIguais());
            item.createCell(2).setCellValue(resultado.somente1().size());
            item.createCell(3).setCellValue(resultado.somente2().size());
            item.createCell(4).setCellValue(resultado.semelhantes().size());
            item.createCell(5).setCellValue(resultado.duplicados1().size());
            item.createCell(6).setCellValue(resultado.duplicados2().size());
            item.createCell(7).setCellValue(resultado.temDiferencas() ? "Sim" : "Não");
        }
        linha++;

        Row subtitulo = aba.createRow(linha++);
        Cell celulaSubtitulo = subtitulo.createCell(0);
        celulaSubtitulo.setCellValue("Arquivos comparados");
        celulaSubtitulo.setCellStyle(estiloTitulo(livro));
        escreverCabecalho(aba, linha++, cabecalho,
                "Comparação", nome1, "Aba 1", "Registros 1",
                nome2, "Aba 2", "Registros 2");
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            Row item = aba.createRow(linha++);
            item.createCell(0).setCellValue(comparacao.rotulo(i));
            item.createCell(1).setCellValue(nomeFonte(resultado.origem1()));
            item.createCell(2).setCellValue(rotuloAba(resultado.origem1()));
            item.createCell(3).setCellValue(resultado.origem1().totalRegistros());
            item.createCell(4).setCellValue(nomeFonte(resultado.origem2()));
            item.createCell(5).setCellValue(rotuloAba(resultado.origem2()));
            item.createCell(6).setCellValue(resultado.origem2().totalRegistros());
        }
        int[] larguras = {38, 34, 24, 14, 34, 24, 14};
        for (int i = 0; i < larguras.length; i++) {
            aba.setColumnWidth(i, larguras[i] * 256);
        }
        aba.createFreezePane(0, 3);
    }

    private static void criarAbaIguais(Workbook livro, ComparacaoMultipla comparacao,
                                       boolean multipla, CellStyle cabecalho) {
        String nome1 = "Arquivo 1";
        String nome2 = "Arquivo 2";
        if (!multipla && !comparacao.resultados().isEmpty()) {
            nome1 = nomeFonteColuna(comparacao.resultados().get(0).origem1());
            nome2 = nomeFonteColuna(comparacao.resultados().get(0).origem2());
        }
        Sheet aba = iniciarAba(livro, "Nomes iguais", cabecalho,
                comRotulo(multipla, "Nome — " + nome1, "Linha", "Exames — " + nome1,
                        "Convênios — " + nome1, "Nome — " + nome2, "Linha",
                        "Exames — " + nome2, "Convênios — " + nome2, "Situação", "Data"),
                comRotulo(multipla, 32, 8, 32, 18, 32, 8, 32, 18, 40, 24));
        int linha = 1;
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            for (NomeIgual igual : resultado.iguais()) {
                Row item = novaLinha(aba, linha++, multipla, comparacao.rotulo(i));
                int c = inicio(multipla);
                item.createCell(c++).setCellValue(igual.nome1());
                item.createCell(c++).setCellValue(igual.linha1());
                item.createCell(c++).setCellValue(igual.exames1Texto());
                item.createCell(c++).setCellValue(igual.convenios1Texto());
                item.createCell(c++).setCellValue(igual.nome2());
                item.createCell(c++).setCellValue(igual.linha2());
                item.createCell(c++).setCellValue(igual.exames2Texto());
                item.createCell(c++).setCellValue(igual.convenios2Texto());
                item.createCell(c++).setCellValue(situacao(igual, resultado));
                item.createCell(c).setCellValue(textoData(igual.datas1(), igual.datas2()));
            }
        }
        terminarAba(aba, linha);
    }

    private static void criarAbaConferencia(Workbook livro, ComparacaoMultipla comparacao,
                                            boolean multipla, double limiarExames,
                                            CellStyle cabecalho, String nomeAba) {
        Sheet aba = iniciarAba(livro, nomeAba, cabecalho,
                comRotulo(multipla, "Nome", "Exame", "Feito", "Motivo", "Data"),
                comRotulo(multipla, 30, 42, 8, 60, 24));
        int linha = 1;
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            for (ConferenciaExame conferencia
                    : ConferenciaExames.gerar(resultado, limiarExames)) {
                Row item = novaLinha(aba, linha++, multipla, comparacao.rotulo(i));
                int c = inicio(multipla);
                item.createCell(c++).setCellValue(conferencia.paciente());
                item.createCell(c++).setCellValue(conferencia.exame());
                item.createCell(c++).setCellValue(conferencia.feitoTexto());
                item.createCell(c++).setCellValue(conferencia.motivo());
                item.createCell(c).setCellValue(conferencia.dataTexto());
            }
        }
        terminarAba(aba, linha);
    }

    private static void criarAbaConvenios(Workbook livro, ComparacaoMultipla comparacao,
                                          boolean multipla, CellStyle cabecalho) {
        String nome1 = "Arquivo 1";
        String nome2 = "Arquivo 2";
        if (!multipla && !comparacao.resultados().isEmpty()) {
            nome1 = nomeFonteColuna(comparacao.resultados().get(0).origem1());
            nome2 = nomeFonteColuna(comparacao.resultados().get(0).origem2());
        }
        Sheet aba = iniciarAba(livro, "Convênios", cabecalho,
                comRotulo(multipla, "Nome", "Exames — " + nome1, "Convênio — " + nome1,
                        "Exames — " + nome2, "Convênio — " + nome2),
                comRotulo(multipla, 32, 28, 20, 28, 20));
        int linha = 1;
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            for (ConvenioPaciente convenio : ConvenioPaciente.comparar(resultado)) {
                Row item = novaLinha(aba, linha++, multipla, comparacao.rotulo(i));
                int c = inicio(multipla);
                item.createCell(c++).setCellValue(convenio.nome());
                item.createCell(c++).setCellValue(convenio.exames1Texto());
                item.createCell(c++).setCellValue(convenio.convenios1Texto());
                item.createCell(c++).setCellValue(convenio.exames2Texto());
                item.createCell(c).setCellValue(convenio.convenios2Texto());
            }
        }
        terminarAba(aba, linha);
    }

    private static void criarAbaSomente(Workbook livro, ComparacaoMultipla comparacao,
                                        boolean multipla, boolean arquivo1,
                                        CellStyle cabecalho, String nomeAba) {
        Sheet aba = iniciarAba(livro, nomeAba, cabecalho,
                comRotulo(multipla, "Linha", "Nome", "Exame", "Convênio", "Data"),
                comRotulo(multipla, 8, 32, 32, 18, 24));
        int linha = 1;
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            List<RegistroNome> registros = arquivo1
                    ? resultado.somente1()
                    : resultado.somente2();
            for (RegistroNome registro : registros) {
                Row item = novaLinha(aba, linha++, multipla, comparacao.rotulo(i));
                int c = inicio(multipla);
                item.createCell(c++).setCellValue(registro.linha());
                item.createCell(c++).setCellValue(registro.original());
                item.createCell(c++).setCellValue(registro.exame());
                item.createCell(c++).setCellValue(registro.convenio());
                item.createCell(c).setCellValue(Datas.ouTraco(registro.data()));
            }
        }
        terminarAba(aba, linha);
    }

    private static void criarAbaSemelhantes(Workbook livro, ComparacaoMultipla comparacao,
                                            boolean multipla, CellStyle cabecalho) {
        String nome1 = "Arquivo 1";
        String nome2 = "Arquivo 2";
        if (!multipla && !comparacao.resultados().isEmpty()) {
            nome1 = nomeFonteColuna(comparacao.resultados().get(0).origem1());
            nome2 = nomeFonteColuna(comparacao.resultados().get(0).origem2());
        }
        Sheet aba = iniciarAba(livro, "Nomes semelhantes", cabecalho,
                comRotulo(multipla, "Nome — " + nome1, "Linha", "Exames — " + nome1,
                        "Convênios — " + nome1, "Nome — " + nome2, "Linha",
                        "Exames — " + nome2, "Convênios — " + nome2, "Similaridade",
                        "Data"),
                comRotulo(multipla, 30, 8, 28, 16, 30, 8, 28, 16, 12, 24));
        int linha = 1;
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            for (ParSemelhante par : resultado.semelhantes()) {
                Row item = novaLinha(aba, linha++, multipla, comparacao.rotulo(i));
                int c = inicio(multipla);
                item.createCell(c++).setCellValue(par.nome1());
                item.createCell(c++).setCellValue(par.linha1());
                item.createCell(c++).setCellValue(par.exames1Texto());
                item.createCell(c++).setCellValue(par.convenios1Texto());
                item.createCell(c++).setCellValue(par.nome2());
                item.createCell(c++).setCellValue(par.linha2());
                item.createCell(c++).setCellValue(par.exames2Texto());
                item.createCell(c++).setCellValue(par.convenios2Texto());
                item.createCell(c++).setCellValue(
                        String.format(PT_BR, "%.1f%%", par.similaridade() * 100));
                item.createCell(c).setCellValue(textoData(par.datas1(), par.datas2()));
            }
        }
        terminarAba(aba, linha);
    }

    private static void criarAbaDuplicados(Workbook livro, ComparacaoMultipla comparacao,
                                           boolean multipla, CellStyle cabecalho) {
        Sheet aba = iniciarAba(livro, "Nomes duplicados", cabecalho,
                comRotulo(multipla, "Arquivo", "Nome", "Exame", "Convênio", "Linhas", "Data"),
                comRotulo(multipla, 10, 32, 32, 18, 18, 24));
        int linha = 1;
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            for (Duplicado duplicado : resultado.duplicados1()) {
                linha = escreverDuplicado(aba, linha, multipla, comparacao.rotulo(i),
                        nomeFonteColuna(resultado.origem1()), duplicado);
            }
            for (Duplicado duplicado : resultado.duplicados2()) {
                linha = escreverDuplicado(aba, linha, multipla, comparacao.rotulo(i),
                        nomeFonteColuna(resultado.origem2()), duplicado);
            }
        }
        terminarAba(aba, linha);
    }

    private static void criarAbaConsolidado(Workbook livro, ConsolidadoNomes consolidado,
                                            CellStyle cabecalho) {
        int origens = consolidado.origens();
        List<Integer> origensComData = consolidado.origensComData();
        String[] colunas = new String[2 + origens + origensComData.size()];
        colunas[0] = "Nome";
        colunas[1] = "Exames";
        int posicao = 2;
        for (int i = 1; i <= origens; i++) {
            colunas[posicao++] = "Convênio " + i;
        }
        int numeroData = 1;
        for (int ignorado : origensComData) {
            colunas[posicao++] = "Data " + numeroData++;
        }

        int[] larguras = new int[colunas.length];
        larguras[0] = 32;
        larguras[1] = 80;
        for (int i = 2; i < 2 + origens; i++) {
            larguras[i] = 18;
        }
        for (int i = 2 + origens; i < larguras.length; i++) {
            larguras[i] = 14;
        }

        Sheet aba = iniciarAba(livro, "Consolidado", cabecalho, colunas, larguras);
        CellStyle corpo = livro.createCellStyle();
        corpo.setWrapText(true);
        corpo.setVerticalAlignment(VerticalAlignment.TOP);

        Map<Integer, CellStyle> estilosExames = new HashMap<>();
        int linha = 1;
        for (ConsolidadoNomes.Linha item : consolidado.linhas()) {
            List<ConsolidadoNomes.Exame> exames = item.examesDetalhados();
            if (exames.isEmpty()) {
                Row registro = aba.createRow(linha++);
                preencherDadosConsolidado(registro, item, corpo, origens, origensComData);
                Cell celulaExames = registro.createCell(1);
                celulaExames.setCellValue("—");
                celulaExames.setCellStyle(corpo);
                registro.setHeightInPoints(15f);
                continue;
            }

            int primeiraLinha = linha;
            for (ConsolidadoNomes.Exame exame : exames) {
                Row registro = aba.createRow(linha++);
                if (linha - 1 == primeiraLinha) {
                    preencherDadosConsolidado(registro, item, corpo, origens, origensComData);
                }
                Cell celulaExames = registro.createCell(1);
                celulaExames.setCellValue(exame.texto());
                Color cor = CoresExames.doExame(exame);
                celulaExames.setCellStyle(estilosExames.computeIfAbsent(
                        cor.getRGB(), ignorado -> estiloExame(livro, cor)));
                int partes = Math.max(1, (exame.texto().length() + 79) / 80);
                registro.setHeightInPoints(Math.max(15f, partes * 15f));
            }

            int ultimaLinha = linha - 1;
            if (ultimaLinha > primeiraLinha) {
                aba.addMergedRegion(new CellRangeAddress(primeiraLinha, ultimaLinha, 0, 0));
                for (int coluna = 2; coluna < colunas.length; coluna++) {
                    aba.addMergedRegion(new CellRangeAddress(
                            primeiraLinha, ultimaLinha, coluna, coluna));
                }
            }
        }

        terminarAba(aba, linha);
        adicionarLegendaCores(livro, aba, linha, consolidado.nomesOrigens());
    }

    private static void preencherDadosConsolidado(Row registro, ConsolidadoNomes.Linha item,
                                                  CellStyle corpo, int origens,
                                                  List<Integer> origensComData) {
        Cell nome = registro.createCell(0);
        nome.setCellValue(item.nome());
        nome.setCellStyle(corpo);
        int coluna = 2;
        for (int i = 0; i < origens; i++) {
            Cell convenio = registro.createCell(coluna++);
            convenio.setCellValue(textoOuTraco(item.conveniosPorOrigem().get(i)));
            convenio.setCellStyle(corpo);
        }
        for (int indice : origensComData) {
            Cell data = registro.createCell(coluna++);
            data.setCellValue(textoOuTraco(item.datasPorOrigem().get(indice)));
            data.setCellStyle(corpo);
        }
    }

    /** Cria o estilo de uma etiqueta de exame com fundo na cor do arquivo. */
    private static CellStyle estiloExame(Workbook livro, Color cor) {
        CellStyle estilo = livro.createCellStyle();
        aplicarCorDeFundo(estilo, livro, cor);
        estilo.setWrapText(true);
        estilo.setVerticalAlignment(VerticalAlignment.CENTER);
        return estilo;
    }

    private static CellStyle estiloLegenda(Workbook livro, Color cor) {
        CellStyle estilo = livro.createCellStyle();
        aplicarCorDeFundo(estilo, livro, cor);
        EstilosPlanilha.aplicarBordas(estilo);
        return estilo;
    }

    private static void aplicarCorDeFundo(CellStyle estilo, Workbook livro, Color cor) {
        estilo.setFillForegroundColor(new XSSFColor(cor, null));
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        XSSFFont fonte = (XSSFFont) livro.createFont();
        fonte.setColor(new XSSFColor(CoresExames.doTexto(cor), null));
        fonte.setBold(true);
        estilo.setFont(fonte);
    }

    private static void adicionarLegendaCores(Workbook livro, Sheet aba, int linhaInicial,
                                              List<String> nomesOrigens) {
        if (nomesOrigens.isEmpty()) {
            return;
        }
        int linha = linhaInicial + 1;
        Row titulo = aba.createRow(linha++);
        Cell celulaTitulo = titulo.createCell(0);
        celulaTitulo.setCellValue("Legenda das cores dos exames");
        CellStyle estiloTitulo = livro.createCellStyle();
        Font fonte = livro.createFont();
        fonte.setBold(true);
        estiloTitulo.setFont(fonte);
        celulaTitulo.setCellStyle(estiloTitulo);

        for (int i = 0; i < nomesOrigens.size(); i++) {
            Row item = aba.createRow(linha++);
            Cell legenda = item.createCell(0);
            legenda.setCellValue(nomesOrigens.get(i));
            legenda.setCellStyle(estiloLegenda(livro, CoresExames.porIndice(i)));
        }
        if (nomesOrigens.size() > 1) {
            Row item = aba.createRow(linha);
            Cell legenda = item.createCell(0);
            legenda.setCellValue("Presente em mais de um arquivo");
            legenda.setCellStyle(estiloLegenda(livro, CoresExames.compartilhada()));
        }
    }

    private static void criarAbaResultadoFinal(Workbook livro, ComparacaoMultipla comparacao,
                                               boolean multipla, double limiarExames,
                                               CellStyle cabecalho, String nomeAba) {
        Sheet aba = iniciarAba(livro, nomeAba, cabecalho,
                comRotulo(multipla, "Motivo", "Nome no anterior", "Linha", "Exames no anterior",
                        "Convênios no anterior", "Nome no novo", "Linha", "Exames no novo",
                        "Convênios no novo", "Data"),
                comRotulo(multipla, 38, 30, 8, 38, 22, 30, 8, 38, 22, 22));
        int linha = 1;
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            for (Object[] valores : linhasResultadoFinal(resultado)) {
                Row item = novaLinha(aba, linha++, multipla, comparacao.rotulo(i));
                int c = inicio(multipla);
                for (Object valor : valores) {
                    item.createCell(c++).setCellValue(valor == null ? "" : String.valueOf(valor));
                }
            }
        }
        terminarAba(aba, linha);
    }

    private static String textoOuTraco(String valor) {
        return valor == null || valor.isBlank() ? "—" : valor;
    }

    private static int escreverDuplicado(Sheet aba, int linha, boolean multipla,
                                         String rotulo, String arquivo, Duplicado duplicado) {
        Row item = novaLinha(aba, linha, multipla, rotulo);
        int c = inicio(multipla);
        item.createCell(c++).setCellValue(arquivo);
        item.createCell(c++).setCellValue(duplicado.nome());
        item.createCell(c++).setCellValue(duplicado.exame());
        item.createCell(c++).setCellValue(duplicado.convenio());
        item.createCell(c++).setCellValue(linhas(duplicado));
        item.createCell(c).setCellValue(Datas.ouTraco(duplicado.datas()));
        return linha + 1;
    }

    private static Sheet iniciarAba(Workbook livro, String nome, CellStyle cabecalho,
                                    String[] colunas, int[] larguras) {
        Sheet aba = livro.createSheet(nome);
        escreverCabecalho(aba, 0, cabecalho, colunas);
        for (int i = 0; i < larguras.length; i++) {
            aba.setColumnWidth(i, larguras[i] * 256);
        }
        aba.createFreezePane(0, 1);
        return aba;
    }

    private static void terminarAba(Sheet aba, int proximaLinha) {
        if (proximaLinha == 1) {
            aba.createRow(1).createCell(0)
                    .setCellValue("Nenhum registro nesta categoria.");
        }
        int ultima = Math.max(1, aba.getLastRowNum());
        int ultimaColuna = Math.max(0, aba.getRow(0).getLastCellNum() - 1);
        aba.setAutoFilter(new CellRangeAddress(0, ultima, 0, ultimaColuna));
    }

    private static Row novaLinha(Sheet aba, int numero, boolean multipla, String rotulo) {
        Row linha = aba.createRow(numero);
        if (multipla) {
            linha.createCell(0).setCellValue(rotulo);
        }
        return linha;
    }

    private static int inicio(boolean multipla) {
        return multipla ? 1 : 0;
    }

    private static void escreverCabecalho(Sheet aba, int linha, CellStyle estilo,
                                          String... colunas) {
        Row cabecalho = aba.createRow(linha);
        for (int i = 0; i < colunas.length; i++) {
            Cell celula = cabecalho.createCell(i);
            celula.setCellValue(colunas[i]);
            celula.setCellStyle(estilo);
        }
    }

    private static CellStyle estiloCabecalho(Workbook livro) {
        CellStyle estilo = livro.createCellStyle();
        Font fonte = livro.createFont();
        fonte.setBold(true);
        fonte.setColor(IndexedColors.WHITE.getIndex());
        estilo.setFont(fonte);
        estilo.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return estilo;
    }

    private static CellStyle estiloTitulo(Workbook livro) {
        CellStyle estilo = livro.createCellStyle();
        Font fonte = livro.createFont();
        fonte.setBold(true);
        fonte.setFontHeightInPoints((short) 14);
        estilo.setFont(fonte);
        return estilo;
    }

    private static String rotuloAba(FonteNomes fonte) {
        return fonte.aba() == null || fonte.aba().isBlank()
                ? fonte.tipo().rotulo()
                : fonte.aba();
    }

    /** Nome amigável da fonte; a base congelada não tem um arquivo real. */
    private static String nomeFonte(FonteNomes fonte) {
        String nome = fonte.arquivo().getFileName().toString();
        return "resultado-anterior.csv".equals(nome)
                ? "Resultado anterior (congelado)"
                : nome;
    }

    private static String nomeFonteColuna(FonteNomes fonte) {
        String nome = nomeFonte(fonte);
        int ponto = nome.lastIndexOf('.');
        if (ponto > 0) {
            nome = nome.substring(0, ponto);
        }
        if (nome.length() > 20) {
            nome = nome.substring(0, 19).stripTrailing() + "…";
        }
        return nome;
    }

    private static String[] comRotulo(boolean multipla, String... colunas) {
        if (!multipla) {
            return colunas;
        }
        String[] todas = new String[colunas.length + 1];
        todas[0] = "Comparação";
        System.arraycopy(colunas, 0, todas, 1, colunas.length);
        return todas;
    }

    private static int[] comRotulo(boolean multipla, int... larguras) {
        if (!multipla) {
            return larguras;
        }
        int[] todas = new int[larguras.length + 1];
        todas[0] = 34;
        System.arraycopy(larguras, 0, todas, 1, larguras.length);
        return todas;
    }

    private static String aba(FonteNomes fonte) {
        return fonte.aba() == null ? "" : fonte.aba();
    }

    private static String linhas(Duplicado duplicado) {
        return duplicado.linhas().stream()
                .map(String::valueOf)
                .reduce((a, b) -> a + " | " + b)
                .orElse("");
    }

    static String gerarHtml(ComparacaoMultipla comparacao) {
        return gerarHtml(comparacao, ConferenciaExames.LIMIAR_EXAME);
    }

    static String gerarHtml(ComparacaoMultipla comparacao, double limiarExames) {
        return gerarHtml(comparacao, limiarExames, EnumSet.allOf(SecaoRelatorio.class));
    }

    static String gerarHtml(ComparacaoMultipla comparacao, double limiarExames,
                            Set<SecaoRelatorio> secoes) {
        return gerarHtml(comparacao, limiarExames, secoes, null, Map.of());
    }

    static String gerarHtml(ComparacaoMultipla comparacao, double limiarExames,
                            Set<SecaoRelatorio> secoes, ConsolidadoNomes consolidado,
                            Map<SecaoRelatorio, String> rotulos) {
        boolean multipla = !comparacao.unica();
        StringBuilder html = new StringBuilder();
        html.append("""
                <!DOCTYPE html>
                <html lang="pt-BR">
                <head>
                <meta charset="UTF-8">
                <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'">
                <title>Comparação de nomes</title>
                <style>
                  body { font-family: Segoe UI, Arial, sans-serif; margin: 32px; color: #1f2328; background: #fff; }
                  h1 { font-size: 22px; margin-bottom: 4px; }
                  h2 { font-size: 17px; margin-top: 28px; border-bottom: 1px solid #d0d7de; padding-bottom: 4px; }
                  h3 { font-size: 15px; margin-top: 22px; border-bottom: 1px solid #d0d7de; padding-bottom: 4px; }
                  .sub { color: #57606a; margin-top: 0; }
                  .alerta { padding: 10px 14px; border-radius: 6px; font-weight: 600; display: inline-block; }
                  .com-diferenca { background: #ffebe9; color: #a40e26; }
                  .sem-diferenca { background: #dafbe1; color: #116329; }
                  table { border-collapse: collapse; width: 100%; margin-top: 8px; font-size: 14px; }
                  th, td { border: 1px solid #d0d7de; padding: 6px 8px; text-align: left; vertical-align: top; }
                  th { background: #f6f8fa; }
                  .info { font-size: 14px; color: #57606a; margin: 2px 0; }
                  .num { text-align: right; width: 70px; }
                  .aviso { color: #9a6700; }
                </style>
                </head>
                <body>
                """);

        html.append("<h1>Comparação de nomes</h1>");
        html.append("<p class=\"sub\">Gerado em ").append(DATA_HORA.format(LocalDateTime.now())).append("</p>");

        boolean diferencas = comparacao.temDiferencas();
        String textoAlerta;
        if (multipla) {
            textoAlerta = diferencas
                    ? "Foram encontradas diferenças em " + comparacao.comparacoesComDiferencas()
                    + " de " + comparacao.resultados().size() + " comparações"
                    : "Nenhuma diferença encontrada nas " + comparacao.resultados().size() + " comparações";
        } else {
            textoAlerta = diferencas ? "Foram encontradas diferenças" : "Nenhuma diferença encontrada";
        }
        html.append("<p class=\"alerta ").append(diferencas ? "com-diferenca" : "sem-diferenca")
                .append("\">").append(textoAlerta).append("</p>");

        if (multipla && secoes.contains(SecaoRelatorio.RESUMO)) {
            html.append("<h2>Resumo geral das comparações</h2>");
            html.append("<table><tr><th>Comparação</th><th class=\"num\">Iguais</th>")
                    .append("<th class=\"num\">Só no arquivo 1</th><th class=\"num\">Só no arquivo 2</th>")
                    .append("<th class=\"num\">Semelhantes</th><th>Resultado</th></tr>");
            for (int i = 0; i < comparacao.resultados().size(); i++) {
                ResultadoComparacao resultado = comparacao.resultados().get(i);
                html.append("<tr><td>").append(escapar(comparacao.rotulo(i))).append("</td>")
                        .append("<td class=\"num\">").append(resultado.quantidadeIguais()).append("</td>")
                        .append("<td class=\"num\">").append(resultado.somente1().size()).append("</td>")
                        .append("<td class=\"num\">").append(resultado.somente2().size()).append("</td>")
                        .append("<td class=\"num\">").append(resultado.semelhantes().size()).append("</td>")
                        .append("<td>").append(resultado.temDiferencas() ? "Com diferenças" : "Sem diferenças")
                        .append("</td></tr>");
            }
            html.append("</table>");
        }

        if (!comparacao.avisos().isEmpty()) {
            html.append("<h2>Avisos</h2><ul>");
            for (String aviso : comparacao.avisos()) {
                html.append("<li class=\"aviso\">").append(escapar(aviso)).append("</li>");
            }
            html.append("</ul>");
        }

        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            if (multipla) {
                html.append("<h2>Comparação: ").append(escapar(comparacao.rotulo(i))).append("</h2>");
            }
            anexarResultado(html, resultado, multipla, limiarExames, secoes, rotulos);
        }

        if (secoes.contains(SecaoRelatorio.CONSOLIDADO) && consolidado != null) {
            anexarConsolidado(html, consolidado);
        }
        if (secoes.contains(SecaoRelatorio.RESULTADO_FINAL)) {
            anexarResultadoFinal(html, comparacao);
        }

        html.append("</body></html>");
        return html.toString();
    }

    private static void anexarResultadoFinal(StringBuilder html, ComparacaoMultipla comparacao) {
        boolean multipla = !comparacao.unica();
        html.append("<h2>Resultado final</h2>");
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            List<Object[]> linhas = linhasResultadoFinal(resultado);
            if (multipla) {
                html.append("<h3>").append(escapar(comparacao.rotulo(i))).append("</h3>");
            }
            if (linhas.isEmpty()) {
                html.append("<p class=\"info\">Nenhuma pendência encontrada.</p>");
                continue;
            }
            html.append("<table><tr><th>Motivo</th><th>Nome no anterior</th>")
                    .append("<th class=\"num\">Linha</th><th>Exames no anterior</th>")
                    .append("<th>Convênios no anterior</th><th>Nome no novo</th>")
                    .append("<th class=\"num\">Linha</th><th>Exames no novo</th>")
                    .append("<th>Convênios no novo</th><th>Data</th></tr>");
            for (Object[] linha : linhas) {
                html.append("<tr>");
                for (Object valor : linha) {
                    html.append("<td>").append(escapar(valor == null ? "" : String.valueOf(valor)))
                            .append("</td>");
                }
                html.append("</tr>");
            }
            html.append("</table>");
        }
    }

    private static void anexarConsolidado(StringBuilder html, ConsolidadoNomes consolidado) {
        int origens = consolidado.origens();
        List<Integer> origensComData = consolidado.origensComData();
        html.append("<h2>Consolidado</h2>");
        anexarLegendaCores(html, consolidado.nomesOrigens());
        html.append("<table><tr><th>Nome</th><th>Exames</th>");
        for (int i = 1; i <= origens; i++) {
            html.append("<th>Convênio ").append(i).append("</th>");
        }
        int numeroData = 1;
        for (int ignorado : origensComData) {
            html.append("<th>Data ").append(numeroData++).append("</th>");
        }
        html.append("</tr>");

        for (ConsolidadoNomes.Linha linha : consolidado.linhas()) {
            html.append("<tr><td>").append(escapar(linha.nome())).append("</td><td>");
            if (linha.examesDetalhados().isEmpty()) {
                html.append("—");
            } else {
                for (int i = 0; i < linha.examesDetalhados().size(); i++) {
                    if (i > 0) {
                        html.append("<br>");
                    }
                    ConsolidadoNomes.Exame exame = linha.examesDetalhados().get(i);
                    Color cor = CoresExames.doExame(exame);
                    html.append("<span style=\"background-color:")
                            .append(CoresExames.hexadecimal(cor))
                            .append(";color:")
                            .append(CoresExames.hexadecimal(CoresExames.doTexto(cor)))
                            .append(";padding:1px 4px;white-space:nowrap;\">")
                            .append(escapar(exame.texto())).append("</span>");
                }
            }
            html.append("</td>");
            for (int i = 0; i < origens; i++) {
                html.append("<td>").append(escapar(textoOuTraco(
                        linha.conveniosPorOrigem().get(i)))).append("</td>");
            }
            for (int indice : origensComData) {
                html.append("<td>").append(escapar(textoOuTraco(
                        linha.datasPorOrigem().get(indice)))).append("</td>");
            }
            html.append("</tr>");
        }
        html.append("</table>");
    }

    private static void anexarLegendaCores(StringBuilder html, List<String> nomesOrigens) {
        if (nomesOrigens.isEmpty()) {
            return;
        }
        html.append("<p><strong>Cor dos exames por arquivo:</strong> ");
        for (int i = 0; i < nomesOrigens.size(); i++) {
            anexarEtiquetaCor(html, CoresExames.porIndice(i), nomesOrigens.get(i));
        }
        if (nomesOrigens.size() > 1) {
            anexarEtiquetaCor(html, CoresExames.compartilhada(),
                    "presente em mais de um arquivo");
        }
        html.append("</p>");
    }

    private static void anexarEtiquetaCor(StringBuilder html, Color cor, String texto) {
        html.append("<span style=\"background-color:")
                .append(CoresExames.hexadecimal(cor))
                .append(";color:")
                .append(CoresExames.hexadecimal(CoresExames.doTexto(cor)))
                .append(";padding:1px 4px;margin-right:6px;white-space:nowrap;\">")
                .append(escapar(texto)).append("</span>");
    }

    private static void anexarResultado(StringBuilder html, ResultadoComparacao resultado,
                                       boolean multipla, double limiarExames,
                                       Set<SecaoRelatorio> secoes,
                                       Map<SecaoRelatorio, String> rotulos) {
        String tag = multipla ? "h3" : "h2";
        String nome1 = nomeFonteColuna(resultado.origem1());
        String nome2 = nomeFonteColuna(resultado.origem2());
        if (!multipla) {
            html.append("<h2>Arquivos</h2>");
        }
        anexarInfoArquivos(html, resultado.origem1(), nome1);
        anexarInfoArquivos(html, resultado.origem2(), nome2);

        if (secoes.contains(SecaoRelatorio.RESUMO)) {
            html.append('<').append(tag).append(">Resumo</").append(tag).append('>');
            html.append("<table><tr><th>Item</th><th class=\"num\">Quantidade</th></tr>");
            linhaResumo(html, "Nomes iguais (idênticos)", resultado.quantidadeIguaisIdenticos());
            linhaResumo(html, "Iguais com grafia diferente", resultado.quantidadeIguaisComGrafiaDiferente());
            linhaResumo(html, "Iguais com exames/convênios diferentes", resultado.quantidadeDadosDiferentes());
            linhaResumo(html, rotulo(rotulos, SecaoRelatorio.SOMENTE1), resultado.somente1().size());
            linhaResumo(html, rotulo(rotulos, SecaoRelatorio.SOMENTE2), resultado.somente2().size());
            linhaResumo(html, "Semelhantes (possível mesmo nome)", resultado.semelhantes().size());
            linhaResumo(html, "Duplicados — " + nome1, resultado.duplicados1().size());
            linhaResumo(html, "Duplicados — " + nome2, resultado.duplicados2().size());
            html.append("</table>");
        }

        if (secoes.contains(SecaoRelatorio.IGUAIS)) {
            List<NomeIgual> grafiaDiferente = resultado.iguais().stream()
                    .filter(NomeIgual::grafiaDiferente)
                    .toList();
            if (!grafiaDiferente.isEmpty()) {
                html.append('<').append(tag).append(">Iguais com grafia diferente (")
                        .append(grafiaDiferente.size()).append(")</").append(tag).append('>');
                html.append("<table><tr><th>Nome — ").append(escapar(nome1))
                        .append("</th><th class=\"num\">Linha</th>")
                        .append("<th>Nome — ").append(escapar(nome2))
                        .append("</th><th class=\"num\">Linha</th>")
                        .append("<th>Data</th></tr>");
                for (NomeIgual igual : grafiaDiferente) {
                    html.append("<tr><td>").append(escapar(igual.nome1())).append("</td><td class=\"num\">")
                            .append(igual.linha1()).append("</td><td>").append(escapar(igual.nome2()))
                            .append("</td><td class=\"num\">").append(igual.linha2())
                            .append("</td><td>").append(escapar(textoData(igual.datas1(), igual.datas2())))
                            .append("</td></tr>");
                }
                html.append("</table>");
            }

            if (!resultado.iguais().isEmpty()) {
                html.append('<').append(tag).append(">Nomes iguais e exames/convênios (")
                        .append(resultado.iguais().size()).append(")</").append(tag).append('>');
                html.append("<table><tr><th>Nome — ").append(escapar(nome1))
                        .append("</th><th>Exames — ").append(escapar(nome1))
                        .append("</th><th>Convênios — ").append(escapar(nome1))
                        .append("</th><th>Nome — ").append(escapar(nome2))
                        .append("</th><th>Exames — ").append(escapar(nome2))
                        .append("</th><th>Convênios — ").append(escapar(nome2))
                        .append("</th><th>Situação</th><th>Data</th></tr>");
                for (NomeIgual igual : resultado.iguais()) {
                    html.append("<tr><td>").append(escapar(igual.nome1())).append("</td>")
                            .append("<td>").append(escapar(textoLista(igual.exames1()))).append("</td>")
                            .append("<td>").append(escapar(textoLista(igual.convenios1()))).append("</td>")
                            .append("<td>").append(escapar(igual.nome2())).append("</td>")
                            .append("<td>").append(escapar(textoLista(igual.exames2()))).append("</td>")
                            .append("<td>").append(escapar(textoLista(igual.convenios2()))).append("</td>")
                            .append("<td>").append(escapar(situacao(igual, resultado))).append("</td>")
                            .append("<td>").append(escapar(textoData(igual.datas1(), igual.datas2())))
                            .append("</td></tr>");
                }
                html.append("</table>");
            }
        }

        if (secoes.contains(SecaoRelatorio.SOMENTE1)) {
            tabelaSomente(html, tag, rotulo(rotulos, SecaoRelatorio.SOMENTE1),
                    resultado.origem1(), resultado.somente1());
        }
        if (secoes.contains(SecaoRelatorio.SOMENTE2)) {
            tabelaSomente(html, tag, rotulo(rotulos, SecaoRelatorio.SOMENTE2),
                    resultado.origem2(), resultado.somente2());
        }

        if (secoes.contains(SecaoRelatorio.SEMELHANTES) && !resultado.semelhantes().isEmpty()) {
            html.append('<').append(tag).append(">Nomes semelhantes (")
                    .append(resultado.semelhantes().size()).append(")</").append(tag).append('>');
            html.append("<table><tr><th>Nome — ").append(escapar(nome1))
                    .append("</th><th class=\"num\">Linha</th>")
                    .append("<th>Exames — ").append(escapar(nome1))
                    .append("</th><th>Convênios — ").append(escapar(nome1))
                    .append("</th><th>Nome — ").append(escapar(nome2))
                    .append("</th><th class=\"num\">Linha</th>")
                    .append("<th>Exames — ").append(escapar(nome2))
                    .append("</th><th>Convênios — ").append(escapar(nome2))
                    .append("</th><th class=\"num\">Similaridade</th><th>Data</th></tr>");
            for (ParSemelhante par : resultado.semelhantes()) {
                html.append("<tr><td>").append(escapar(par.nome1())).append("</td><td class=\"num\">")
                        .append(par.linha1()).append("</td>")
                        .append("<td>").append(escapar(textoLista(par.exames1()))).append("</td>")
                        .append("<td>").append(escapar(textoLista(par.convenios1()))).append("</td>")
                        .append("<td>").append(escapar(par.nome2()))
                        .append("</td><td class=\"num\">").append(par.linha2()).append("</td>")
                        .append("<td>").append(escapar(textoLista(par.exames2()))).append("</td>")
                        .append("<td>").append(escapar(textoLista(par.convenios2()))).append("</td>")
                        .append("<td class=\"num\">")
                        .append(String.format(PT_BR, "%.1f%%", par.similaridade() * 100))
                        .append("</td><td>").append(escapar(textoData(par.datas1(), par.datas2())))
                        .append("</td></tr>");
            }
            html.append("</table>");
        }

        if (secoes.contains(SecaoRelatorio.DUPLICADOS)) {
            tabelaDuplicados(html, tag, "Duplicados — " + nome1, resultado.origem1(),
                    resultado.duplicados1());
            tabelaDuplicados(html, tag, "Duplicados — " + nome2, resultado.origem2(),
                    resultado.duplicados2());
        }

        if (secoes.contains(SecaoRelatorio.CONFERENCIA)) {
            List<ConferenciaExame> conferencias = ConferenciaExames.gerar(resultado, limiarExames);
            if (!conferencias.isEmpty()) {
                html.append('<').append(tag).append('>')
                        .append(escapar(rotulo(rotulos, SecaoRelatorio.CONFERENCIA)))
                        .append(" (").append(conferencias.size()).append(")</")
                        .append(tag).append('>');
                html.append("<table><tr><th>Nome</th><th>Exame</th><th>Feito</th><th>Motivo</th>")
                        .append("<th>Data</th></tr>");
                for (ConferenciaExame conferencia : conferencias) {
                    html.append("<tr><td>").append(escapar(conferencia.paciente())).append("</td><td>")
                            .append(escapar(conferencia.exame())).append("</td><td>")
                            .append(conferencia.feitoTexto()).append("</td><td>")
                            .append(escapar(conferencia.motivo())).append("</td><td>")
                            .append(escapar(conferencia.dataTexto())).append("</td></tr>");
                }
                html.append("</table>");
            }
        }

        if (secoes.contains(SecaoRelatorio.CONVENIOS)) {
            List<ConvenioPaciente> convenios = ConvenioPaciente.comparar(resultado);
            html.append('<').append(tag).append('>')
                    .append(escapar(rotulo(rotulos, SecaoRelatorio.CONVENIOS)))
                    .append(" (").append(convenios.size()).append(")</")
                    .append(tag).append('>');
            if (convenios.isEmpty()) {
                html.append("<p class=\"info\">")
                        .append(resultado.conveniosComparaveis()
                                ? "Nenhum paciente para comparar."
                                : "A comparação de convênios não está disponível porque "
                                + "um dos arquivos não possui coluna de convênio.")
                        .append("</p>");
            } else {
                html.append("<table><tr><th>Nome</th><th>Exames — ")
                        .append(escapar(nome1)).append("</th><th>Convênio — ")
                        .append(escapar(nome1)).append("</th><th>Exames — ")
                        .append(escapar(nome2)).append("</th><th>Convênio — ")
                        .append(escapar(nome2)).append("</th></tr>");
                for (ConvenioPaciente convenio : convenios) {
                    html.append("<tr><td>").append(escapar(convenio.nome()))
                            .append("</td><td>").append(escapar(convenio.exames1Texto()))
                            .append("</td><td>").append(escapar(convenio.convenios1Texto()))
                            .append("</td><td>").append(escapar(convenio.exames2Texto()))
                            .append("</td><td>").append(escapar(convenio.convenios2Texto()))
                            .append("</td></tr>");
                }
                html.append("</table>");
            }
        }

        if (secoes.contains(SecaoRelatorio.IGUAIS) && resultado.iguais().isEmpty()) {
            html.append("<p class=\"info\">Não há nomes em comum entre os arquivos.</p>");
        }
    }

    private static void anexarInfoArquivos(StringBuilder html, FonteNomes fonte, String rotulo) {
        String nome = nomeFonte(fonte);
        String local = nome.startsWith("Resultado anterior")
                ? nome
                : fonte.arquivo().toAbsolutePath().toString();
        html.append("<p class=\"info\"><strong>").append(rotulo).append(" (")
                .append(escapar(fonte.tipo().rotulo())).append("):</strong> ")
                .append(escapar(local));
        if (fonte.aba() != null && !fonte.aba().isBlank()) {
            html.append("<br><strong>Aba:</strong> ").append(escapar(fonte.aba()));
        }
        html.append("<br><strong>Coluna:</strong> ").append(escapar(fonte.coluna()))
                .append("<br><strong>Registros:</strong> ").append(fonte.totalRegistros())
                .append(" | <strong>Nomes distintos:</strong> ").append(fonte.totalNomesDistintos())
                .append("</p>");
    }

    private static void linhaResumo(StringBuilder html, String item, int quantidade) {
        html.append("<tr><td>").append(escapar(item)).append("</td><td class=\"num\">")
                .append(quantidade).append("</td></tr>");
    }

    private static void tabelaSomente(StringBuilder html, String tag, String titulo, FonteNomes fonte,
                                      List<RegistroNome> registros) {
        if (registros.isEmpty()) {
            return;
        }
        html.append('<').append(tag).append('>').append(escapar(titulo)).append(" — ")
                .append(escapar(nomeFonte(fonte)))
                .append(" (").append(registros.size()).append(")</").append(tag).append('>');
        html.append("<table><tr><th class=\"num\">Linha</th><th>Nome</th><th>Exame</th>")
                .append("<th>Convênio</th><th>Data</th></tr>");
        for (RegistroNome registro : registros) {
            html.append("<tr><td class=\"num\">").append(registro.linha()).append("</td><td>")
                    .append(escapar(registro.original())).append("</td><td>")
                    .append(escapar(registro.exame())).append("</td><td>")
                    .append(escapar(registro.convenio())).append("</td><td>")
                    .append(escapar(Datas.ouTraco(registro.data()))).append("</td></tr>");
        }
        html.append("</table>");
    }

    private static void tabelaDuplicados(StringBuilder html, String tag, String titulo, FonteNomes fonte,
                                         List<Duplicado> duplicados) {
        if (duplicados.isEmpty()) {
            return;
        }
        html.append('<').append(tag).append('>').append(escapar(titulo)).append(" — ")
                .append(escapar(nomeFonte(fonte)))
                .append(" (").append(duplicados.size()).append(")</").append(tag).append('>');
        html.append("<table><tr><th>Nome</th><th>Exame</th><th>Convênio</th><th>Linhas</th>")
                .append("<th>Data</th></tr>");
        for (Duplicado duplicado : duplicados) {
            html.append("<tr><td>").append(escapar(duplicado.nome())).append("</td><td>")
                    .append(escapar(duplicado.exame())).append("</td><td>")
                    .append(escapar(duplicado.convenio())).append("</td><td>")
                    .append(escapar(linhas(duplicado))).append("</td><td>")
                    .append(escapar(Datas.ouTraco(duplicado.datas()))).append("</td></tr>");
        }
        html.append("</table>");
    }

    private static String textoLista(List<String> valores) {
        if (valores == null || valores.isEmpty()) {
            return "—";
        }
        return String.join("; ", valores);
    }

    private static String textoData(List<String> datas1, List<String> datas2) {
        String texto = Datas.comparacao(datas1, datas2);
        return texto.isEmpty() ? "—" : texto;
    }

    private static String situacao(NomeIgual igual, ResultadoComparacao resultado) {
        return SituacaoNome.descrever(igual, resultado);
    }

    private static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
