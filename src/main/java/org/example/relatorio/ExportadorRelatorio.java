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
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.comparacao.ComparacaoMultipla;
import org.example.comparacao.ConferenciaExame;
import org.example.comparacao.ConferenciaExames;
import org.example.comparacao.Datas;
import org.example.comparacao.Duplicado;
import org.example.comparacao.NomeIgual;
import org.example.comparacao.ParSemelhante;
import org.example.comparacao.ResultadoComparacao;
import org.example.excecao.LeituraException;
import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;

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
import java.util.List;
import java.util.Locale;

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
        try {
            Path pai = destino.toAbsolutePath().getParent();
            if (pai != null) {
                Files.createDirectories(pai);
            }

            String nome = destino.getFileName().toString().toLowerCase(Locale.ROOT);
            if (nome.endsWith(".xlsx")) {
                exportarXlsx(comparacao, destino, limiarExames);
            } else if (nome.endsWith(".csv")) {
                exportarCsv(comparacao, destino);
            } else if (nome.endsWith(".html") || nome.endsWith(".htm")) {
                Files.writeString(destino, gerarHtml(comparacao, limiarExames), StandardCharsets.UTF_8);
            } else {
                exportarTexto(comparacao, destino);
            }
        } catch (IOException e) {
            throw new LeituraException("Não foi possível salvar o relatório em '" + destino + "': "
                    + e.getMessage(), e);
        }
    }

    private static void exportarTexto(ComparacaoMultipla comparacao, Path destino) throws IOException {
        try (PrintStream saida = new PrintStream(Files.newOutputStream(destino), true, StandardCharsets.UTF_8)) {
            RelatorioConsole.imprimir(comparacao, saida, false);
        }
    }

    private static void exportarCsv(ComparacaoMultipla comparacao, Path destino) throws IOException {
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

                    for (NomeIgual igual : resultado.iguais()) {
                        registrar(impressora, 
                                igual.grafiaDiferente() ? "IGUAL_GRAFIA_DIFERENTE" : "IGUAL",
                                nomeArquivo1, aba1, igual.nome1(), igual.linha1(),
                                igual.exames1Texto(), igual.convenios1Texto(),
                                nomeArquivo2, aba2, igual.nome2(), igual.linha2(),
                                igual.exames2Texto(), igual.convenios2Texto(), "",
                                Datas.comparacao(igual.datas1(), igual.datas2()));
                    }
                    for (RegistroNome registro : resultado.somente1()) {
                        registrar(impressora, "SOMENTE_ARQUIVO_1",
                                nomeArquivo1, aba1, registro.original(), registro.linha(),
                                registro.exame(), registro.convenio(),
                                nomeArquivo2, aba2, "", "", "", "", "",
                                registro.data());
                    }
                    for (RegistroNome registro : resultado.somente2()) {
                        registrar(impressora, "SOMENTE_ARQUIVO_2",
                                nomeArquivo1, aba1, "", "", "", "",
                                nomeArquivo2, aba2, registro.original(), registro.linha(),
                                registro.exame(), registro.convenio(), "",
                                registro.data());
                    }
                    for (ParSemelhante par : resultado.semelhantes()) {
                        registrar(impressora, "SEMELHANTE",
                                nomeArquivo1, aba1, par.nome1(), par.linha1(),
                                par.exames1Texto(), par.convenios1Texto(),
                                nomeArquivo2, aba2, par.nome2(), par.linha2(),
                                par.exames2Texto(), par.convenios2Texto(),
                                String.format(Locale.ROOT, "%.3f", par.similaridade()),
                                Datas.comparacao(par.datas1(), par.datas2()));
                    }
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
        }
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

    private static void exportarXlsx(ComparacaoMultipla comparacao, Path destino,
                                     double limiarExames) throws IOException {
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            boolean multipla = !comparacao.unica();
            CellStyle cabecalho = estiloCabecalho(livro);
            criarResumo(livro, comparacao, cabecalho);
            criarAbaIguais(livro, comparacao, multipla, cabecalho);
            criarAbaConferencia(livro, comparacao, multipla, limiarExames, cabecalho);
            criarAbaSomente(livro, comparacao, multipla, true, cabecalho);
            criarAbaSomente(livro, comparacao, multipla, false, cabecalho);
            criarAbaSemelhantes(livro, comparacao, multipla, cabecalho);
            criarAbaDuplicados(livro, comparacao, multipla, cabecalho);
            try (OutputStream saida = Files.newOutputStream(destino)) {
                livro.write(saida);
            }
        }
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

        escreverCabecalho(aba, linha++, cabecalho,
                "Comparação", "Iguais", "Só no arquivo 1", "Só no arquivo 2",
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
                "Comparação", "Arquivo 1", "Aba 1", "Registros 1",
                "Arquivo 2", "Aba 2", "Registros 2");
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
        Sheet aba = iniciarAba(livro, "Iguais", cabecalho,
                comRotulo(multipla, "Nome no arquivo 1", "Linha", "Exames 1", "Convênios 1",
                        "Nome no arquivo 2", "Linha", "Exames 2", "Convênios 2", "Situação",
                        "Data"),
                comRotulo(multipla, 32, 8, 32, 18, 32, 8, 32, 18, 18, 24));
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
                item.createCell(c++).setCellValue(situacao(igual));
                item.createCell(c).setCellValue(textoData(igual.datas1(), igual.datas2()));
            }
        }
        terminarAba(aba, linha);
    }

    private static void criarAbaConferencia(Workbook livro, ComparacaoMultipla comparacao,
                                            boolean multipla, double limiarExames,
                                            CellStyle cabecalho) {
        Sheet aba = iniciarAba(livro, "Conferência de exames", cabecalho,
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

    private static void criarAbaSomente(Workbook livro, ComparacaoMultipla comparacao,
                                        boolean multipla, boolean arquivo1,
                                        CellStyle cabecalho) {
        String nomeAba = arquivo1 ? "Somente no arquivo 1" : "Somente no arquivo 2";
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
        Sheet aba = iniciarAba(livro, "Semelhantes", cabecalho,
                comRotulo(multipla, "Nome no arquivo 1", "Linha", "Exames 1", "Convênios 1",
                        "Nome no arquivo 2", "Linha", "Exames 2", "Convênios 2", "Similaridade",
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
        Sheet aba = iniciarAba(livro, "Duplicados", cabecalho,
                comRotulo(multipla, "Arquivo", "Nome", "Exame", "Convênio", "Linhas", "Data"),
                comRotulo(multipla, 10, 32, 32, 18, 18, 24));
        int linha = 1;
        for (int i = 0; i < comparacao.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            for (Duplicado duplicado : resultado.duplicados1()) {
                linha = escreverDuplicado(aba, linha, multipla, comparacao.rotulo(i),
                        "Arquivo 1", duplicado);
            }
            for (Duplicado duplicado : resultado.duplicados2()) {
                linha = escreverDuplicado(aba, linha, multipla, comparacao.rotulo(i),
                        "Arquivo 2", duplicado);
            }
        }
        terminarAba(aba, linha);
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

        if (multipla) {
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
            anexarResultado(html, resultado, multipla, limiarExames);
        }

        html.append("</body></html>");
        return html.toString();
    }

    private static void anexarResultado(StringBuilder html, ResultadoComparacao resultado,
                                       boolean multipla, double limiarExames) {
        String tag = multipla ? "h3" : "h2";
        if (!multipla) {
            html.append("<h2>Arquivos</h2>");
        }
        anexarInfoArquivos(html, resultado.origem1(), "Arquivo 1");
        anexarInfoArquivos(html, resultado.origem2(), "Arquivo 2");

        html.append('<').append(tag).append(">Resumo</").append(tag).append('>');
        html.append("<table><tr><th>Item</th><th class=\"num\">Quantidade</th></tr>");
        linhaResumo(html, "Nomes iguais (idênticos)", resultado.quantidadeIguaisIdenticos());
        linhaResumo(html, "Iguais com grafia diferente", resultado.quantidadeIguaisComGrafiaDiferente());
        linhaResumo(html, "Iguais com exames/convênios diferentes", resultado.quantidadeDadosDiferentes());
        linhaResumo(html, "Somente no arquivo 1", resultado.somente1().size());
        linhaResumo(html, "Somente no arquivo 2", resultado.somente2().size());
        linhaResumo(html, "Semelhantes (possível mesmo nome)", resultado.semelhantes().size());
        linhaResumo(html, "Duplicados no arquivo 1", resultado.duplicados1().size());
        linhaResumo(html, "Duplicados no arquivo 2", resultado.duplicados2().size());
        html.append("</table>");

        List<NomeIgual> grafiaDiferente = resultado.iguais().stream()
                .filter(NomeIgual::grafiaDiferente)
                .toList();
        if (!grafiaDiferente.isEmpty()) {
            html.append('<').append(tag).append(">Iguais com grafia diferente (")
                    .append(grafiaDiferente.size()).append(")</").append(tag).append('>');
            html.append("<table><tr><th>Nome no arquivo 1</th><th class=\"num\">Linha</th>")
                    .append("<th>Nome no arquivo 2</th><th class=\"num\">Linha</th>")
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

        tabelaSomente(html, tag, "Somente no arquivo 1", resultado.origem1(), resultado.somente1());
        tabelaSomente(html, tag, "Somente no arquivo 2", resultado.origem2(), resultado.somente2());

        if (!resultado.iguais().isEmpty()) {
            html.append('<').append(tag).append(">Nomes iguais e exames/convênios (")
                    .append(resultado.iguais().size()).append(")</").append(tag).append('>');
            html.append("<table><tr><th>Nome no arquivo 1</th><th>Exames 1</th><th>Convênios 1</th>")
                    .append("<th>Nome no arquivo 2</th><th>Exames 2</th><th>Convênios 2</th>")
                    .append("<th>Situação</th><th>Data</th></tr>");
            for (NomeIgual igual : resultado.iguais()) {
                html.append("<tr><td>").append(escapar(igual.nome1())).append("</td>")
                        .append("<td>").append(escapar(textoLista(igual.exames1()))).append("</td>")
                        .append("<td>").append(escapar(textoLista(igual.convenios1()))).append("</td>")
                        .append("<td>").append(escapar(igual.nome2())).append("</td>")
                        .append("<td>").append(escapar(textoLista(igual.exames2()))).append("</td>")
                        .append("<td>").append(escapar(textoLista(igual.convenios2()))).append("</td>")
                        .append("<td>").append(escapar(situacao(igual))).append("</td>")
                        .append("<td>").append(escapar(textoData(igual.datas1(), igual.datas2())))
                        .append("</td></tr>");
            }
            html.append("</table>");
        }

        if (!resultado.semelhantes().isEmpty()) {
            html.append('<').append(tag).append(">Nomes semelhantes (")
                    .append(resultado.semelhantes().size()).append(")</").append(tag).append('>');
            html.append("<table><tr><th>Nome no arquivo 1</th><th class=\"num\">Linha</th>")
                    .append("<th>Exames 1</th><th>Convênios 1</th>")
                    .append("<th>Nome no arquivo 2</th><th class=\"num\">Linha</th>")
                    .append("<th>Exames 2</th><th>Convênios 2</th>")
                    .append("<th class=\"num\">Similaridade</th><th>Data</th></tr>");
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

        tabelaDuplicados(html, tag, "Duplicados no arquivo 1", resultado.origem1(), resultado.duplicados1());
        tabelaDuplicados(html, tag, "Duplicados no arquivo 2", resultado.origem2(), resultado.duplicados2());

        List<ConferenciaExame> conferencias = ConferenciaExames.gerar(resultado, limiarExames);
        if (!conferencias.isEmpty()) {
            html.append('<').append(tag).append(">Conferência de exames (")
                    .append(conferencias.size()).append(")</").append(tag).append('>');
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

        if (resultado.iguais().isEmpty()) {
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

    private static String situacao(NomeIgual igual) {
        if (igual.grafiaDiferente() && igual.dadosDiferentes()) {
            return "Grafia e dados diferentes";
        }
        if (igual.grafiaDiferente()) {
            return "Grafia diferente";
        }
        if (igual.dadosDiferentes()) {
            return "Dados diferentes";
        }
        return "Idêntico";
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
