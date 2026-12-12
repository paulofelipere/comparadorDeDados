package org.example.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import technology.tabula.ObjectExtractor;
import technology.tabula.Page;
import technology.tabula.RectangularTextContainer;
import technology.tabula.Table;
import technology.tabula.extractors.BasicExtractionAlgorithm;
import technology.tabula.extractors.SpreadsheetExtractionAlgorithm;
import org.example.excel.EstilosPlanilha;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Converte as tabelas de um arquivo PDF em uma planilha XLSX.
 *
 * <p>Todas as páginas com conteúdo são reunidas em uma única aba contínua ("Dados"). A extração
 * usa o Tabula para reconhecer tabelas com linhas/colunas; quando isso não é possível, o texto
 * da página é convertido em linhas e colunas por delimitadores (tabulação, ponto e vírgula,
 * barra vertical ou espaços repetidos). Cabeçalhos idênticos repetidos no início das páginas
 * seguintes são removidos.</p>
 *
 * <p>PDFs escaneados (somente imagem) não possuem texto extraível e precisam de OCR antes da
 * conversão.</p>
 */
public final class ConversorPdfXlsx {

    static {
        // Evita avisos de cache de fontes e de extração no console do usuário.
        Logger.getLogger("org.apache.pdfbox").setLevel(Level.SEVERE);
        Logger.getLogger("technology.tabula").setLevel(Level.SEVERE);
    }

    private ConversorPdfXlsx() {
    }

    public static ResultadoConversao converter(Path arquivoPdf, Path arquivoXlsx) {
        validar(arquivoPdf, arquivoXlsx);

        var formatoAtendimentos = ExtratorAtendimentosPdf.detectar(arquivoPdf);
        if (formatoAtendimentos.isPresent()) {
            return ExtratorAtendimentosPdf.converter(arquivoPdf, arquivoXlsx, formatoAtendimentos.get());
        }

        try (PDDocument documento = PDDocument.load(arquivoPdf.toFile());
             XSSFWorkbook livro = new XSSFWorkbook()) {

            CellStyle estiloCabecalho = criarEstiloCabecalho(livro);
            CellStyle estiloCorpo = criarEstiloCorpo(livro);
            SpreadsheetExtractionAlgorithm algoritmoPlanilha = new SpreadsheetExtractionAlgorithm();
            BasicExtractionAlgorithm algoritmoBasico = new BasicExtractionAlgorithm();

            int paginas = documento.getNumberOfPages();
            List<List<String>> todasLinhas = new ArrayList<>();

            try (ObjectExtractor extrator = new ObjectExtractor(documento)) {
                for (int numeroPagina = 1; numeroPagina <= paginas; numeroPagina++) {
                    List<List<String>> linhas = extrairPagina(documento, extrator,
                            algoritmoPlanilha, algoritmoBasico, numeroPagina);
                    if (linhas.isEmpty()) {
                        continue;
                    }
                    // Evita repetir no meio da planilha um cabeçalho idêntico ao da primeira página.
                    if (!todasLinhas.isEmpty() && linhas.get(0).equals(todasLinhas.get(0))) {
                        linhas = new ArrayList<>(linhas.subList(1, linhas.size()));
                    }
                    todasLinhas.addAll(linhas);
                }
            }

            if (todasLinhas.isEmpty()) {
                return ConversorOcrPdf.converter(arquivoPdf, arquivoXlsx);
            }

            Sheet folha = livro.createSheet("Dados");
            escreverFolha(folha, todasLinhas, estiloCabecalho, estiloCorpo);

            Path pai = arquivoXlsx.toAbsolutePath().getParent();
            if (pai != null) {
                Files.createDirectories(pai);
            }
            try (OutputStream saida = Files.newOutputStream(arquivoXlsx)) {
                livro.write(saida);
            }

            return new ResultadoConversao(arquivoPdf, arquivoXlsx, paginas, 1, todasLinhas.size());
        } catch (InvalidPasswordException e) {
            throw new ConversaoException("O PDF está protegido por senha e não pode ser convertido.", e);
        } catch (IOException | RuntimeException e) {
            if (e instanceof ConversaoException conversao) {
                throw conversao;
            }
            throw new ConversaoException("Não foi possível converter o PDF '" + arquivoPdf
                    + "': " + e.getMessage(), e);
        }
    }

    /** Deriva o nome do XLSX a partir do PDF (mesma pasta e nome base). */
    public static Path saidaPadrao(Path arquivoPdf) {
        String nome = arquivoPdf.getFileName() == null ? "saida.pdf" : arquivoPdf.getFileName().toString();
        int ponto = nome.lastIndexOf('.');
        String base = ponto > 0 ? nome.substring(0, ponto) : nome;
        return arquivoPdf.resolveSibling(base + ".xlsx");
    }

    private static void validar(Path arquivoPdf, Path arquivoXlsx) {
        if (arquivoPdf == null || !Files.isRegularFile(arquivoPdf)) {
            throw new ConversaoException("Arquivo PDF não encontrado: "
                    + (arquivoPdf == null ? "(não informado)" : arquivoPdf.toAbsolutePath()));
        }
        if (arquivoXlsx == null) {
            throw new ConversaoException("Informe o arquivo XLSX de saída.");
        }
        if (arquivoPdf.toAbsolutePath().normalize().equals(arquivoXlsx.toAbsolutePath().normalize())) {
            throw new ConversaoException("O arquivo de saída deve ser diferente do PDF de entrada.");
        }
        validarDestino(arquivoXlsx);
    }

    private static void validarDestino(Path destino) {
        if (!Files.exists(destino)) {
            return;
        }
        try (FileChannel ignorado = FileChannel.open(destino, StandardOpenOption.WRITE)) {
            // O arquivo existe e pode ser aberto para escrita.
        } catch (FileSystemException e) {
            if (arquivoEmUso(e)) {
                throw new ConversaoException("O arquivo XLSX de saída está aberto em outro "
                        + "programa:\n" + destino.toAbsolutePath()
                        + "\n\nFeche-o no Excel/LibreOffice ou escolha outro nome.", e);
            }
            throw new ConversaoException("Não foi possível gravar no arquivo XLSX de saída:\n"
                    + destino.toAbsolutePath()
                    + "\n\nVerifique se ele está aberto em outro programa ou se você tem "
                    + "permissão de escrita.", e);
        } catch (IOException e) {
            throw new ConversaoException("Não foi possível gravar no arquivo XLSX de saída:\n"
                    + destino.toAbsolutePath()
                    + "\n\nVerifique se ele está aberto em outro programa ou se você tem "
                    + "permissão de escrita.", e);
        }
    }

    /** Reconhece mensagens de arquivo bloqueado em Windows em português e inglês. */
    private static boolean arquivoEmUso(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            String mensagem = atual.getMessage();
            if (mensagem == null) {
                continue;
            }
            String texto = mensagem.toLowerCase(java.util.Locale.ROOT);
            if (texto.contains("being used by another process")
                    || texto.contains("used by another process")
                    || texto.contains("sharing violation")
                    || texto.contains("cannot access the file")
                    || texto.contains("outro processo")
                    || texto.contains("sendo usado")
                    || texto.contains("em uso")
                    || texto.contains("bloqueado")) {
                return true;
            }
        }
        return false;
    }

    private static List<List<String>> extrairPagina(PDDocument documento, ObjectExtractor extrator,
                                                    SpreadsheetExtractionAlgorithm algoritmoPlanilha,
                                                    BasicExtractionAlgorithm algoritmoBasico,
                                                    int numeroPagina) throws IOException {
        List<List<String>> linhas = new ArrayList<>();

        Page pagina = null;
        try {
            pagina = extrator.extract(numeroPagina);
        } catch (RuntimeException ignored) {
            // Cai para a extração de texto.
        }

        if (pagina != null) {
            try {
                List<Table> tabelas = algoritmoPlanilha.extract(pagina);
                if (tabelas.isEmpty()) {
                    tabelas = algoritmoBasico.extract(pagina);
                }
                for (Table tabela : tabelas) {
                    List<List<String>> linhasTabela = converterTabela(tabela);
                    if (!linhasTabela.isEmpty()) {
                        if (!linhas.isEmpty()) {
                            linhas.add(List.of());
                        }
                        linhas.addAll(linhasTabela);
                    }
                }
            } catch (RuntimeException ignored) {
                // Cai para a extração de texto.
            }
        }

        if (linhas.isEmpty()) {
            linhas = textoParaLinhas(extrairTexto(documento, numeroPagina));
        }

        return limparLinhas(linhas);
    }

    private static List<List<String>> converterTabela(Table tabela) {
        List<List<String>> linhas = new ArrayList<>();
        for (List<RectangularTextContainer> linha : tabela.getRows()) {
            List<String> celulas = new ArrayList<>(linha.size());
            for (RectangularTextContainer celula : linha) {
                celulas.add(limparTexto(celula.getText()));
            }
            if (celulas.stream().anyMatch(texto -> !texto.isEmpty())) {
                linhas.add(celulas);
            }
        }
        return linhas;
    }

    private static String extrairTexto(PDDocument documento, int numeroPagina) throws IOException {
        PDFTextStripper extrator = new PDFTextStripper();
        extrator.setStartPage(numeroPagina);
        extrator.setEndPage(numeroPagina);
        extrator.setSortByPosition(true);
        return extrator.getText(documento);
    }

    private static List<List<String>> textoParaLinhas(String texto) {
        List<List<String>> linhas = new ArrayList<>();
        for (String linha : texto.split("\\R")) {
            String limpa = linha.strip();
            if (limpa.isEmpty()) {
                continue;
            }
            String[] partes = dividirLinha(limpa);
            List<String> celulas = new ArrayList<>(partes.length);
            for (String parte : partes) {
                celulas.add(limparTexto(parte));
            }
            if (celulas.stream().anyMatch(texto1 -> !texto1.isEmpty())) {
                linhas.add(celulas);
            }
        }
        return linhas;
    }

    private static String[] dividirLinha(String linha) {
        if (linha.contains("\t")) {
            return linha.split("\t", -1);
        }
        if (linha.contains(";")) {
            return linha.split(";", -1);
        }
        if (linha.contains("|")) {
            return linha.split("\\|", -1);
        }
        if (linha.matches(".*\\s{2,}.*")) {
            return linha.split("\\s{2,}");
        }
        return new String[]{linha};
    }

    private static List<List<String>> limparLinhas(List<List<String>> linhas) {
        List<List<String>> resultado = new ArrayList<>();
        for (List<String> linha : linhas) {
            List<String> celulas = new ArrayList<>(linha.size());
            boolean vazia = true;
            for (String celula : linha) {
                String limpa = limparTexto(celula);
                celulas.add(limpa);
                if (!limpa.isEmpty()) {
                    vazia = false;
                }
            }
            while (!celulas.isEmpty() && celulas.get(celulas.size() - 1).isEmpty()) {
                celulas.remove(celulas.size() - 1);
            }
            if (!vazia && !celulas.isEmpty()) {
                resultado.add(celulas);
            }
        }
        return resultado;
    }

    private static String limparTexto(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace('\u00A0', ' ').replaceAll("\\s+", " ").strip();
    }

    private static CellStyle criarEstiloCabecalho(Workbook livro) {
        Font fonte = livro.createFont();
        fonte.setBold(true);

        CellStyle estilo = livro.createCellStyle();
        estilo.setFont(fonte);
        estilo.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        EstilosPlanilha.aplicarBordas(estilo);
        return estilo;
    }

    private static CellStyle criarEstiloCorpo(Workbook livro) {
        CellStyle estilo = livro.createCellStyle();
        EstilosPlanilha.aplicarBordas(estilo);
        return estilo;
    }

    private static void escreverFolha(Sheet folha, List<List<String>> linhas,
                                      CellStyle estiloCabecalho, CellStyle estiloCorpo) {
        int maiorLinha = 0;
        for (int i = 0; i < linhas.size(); i++) {
            List<String> valores = linhas.get(i);
            Row linha = folha.createRow(i);
            for (int coluna = 0; coluna < valores.size(); coluna++) {
                Cell celula = linha.createCell(coluna);
                celula.setCellValue(valores.get(coluna));
                celula.setCellStyle(i == 0 ? estiloCabecalho : estiloCorpo);
            }
            maiorLinha = Math.max(maiorLinha, valores.size());
        }

        folha.createFreezePane(0, 1);
        for (int coluna = 0; coluna < maiorLinha; coluna++) {
            int maiorTexto = 10;
            for (List<String> valores : linhas) {
                if (coluna < valores.size()) {
                    maiorTexto = Math.max(maiorTexto, valores.get(coluna).length());
                }
            }
            folha.setColumnWidth(coluna, Math.min(60, maiorTexto + 2) * 256);
        }
    }
}
