package org.example.pdf;

import net.sourceforge.tess4j.ITessAPI;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import net.sourceforge.tess4j.Word;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.excel.EstilosPlanilha;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * OCR para PDFs escaneados (sem texto selecionável).
 *
 * <p>As páginas são renderizadas em imagem e reconhecidas pelo Tesseract. Quando o OCR
 * identifica uma tabela com colunas de paciente, exame, data e categoria/convênio, os dados
 * são separados nessas colunas; caso contrário, o texto reconhecido é gravado em uma única
 * coluna na aba "Dados".</p>
 */
public final class ConversorOcrPdf {

    private static final int DPI = 300;
    private static volatile Path tessdataDir;

    static {
        Logger.getLogger("org.apache.pdfbox").setLevel(Level.SEVERE);
        Logger.getLogger("technology.tabula").setLevel(Level.SEVERE);
    }

    private ConversorOcrPdf() {
    }

    public static ResultadoConversao converter(Path arquivoPdf, Path arquivoXlsx) {
        if (arquivoPdf == null || !Files.isRegularFile(arquivoPdf)) {
            throw new ConversaoException("Arquivo PDF não encontrado: "
                    + (arquivoPdf == null ? "(não informado)" : arquivoPdf.toAbsolutePath()));
        }
        if (arquivoXlsx == null) {
            throw new ConversaoException("Informe o arquivo XLSX de saída.");
        }

        try {
            Tesseract tesseract = criarTesseract();

            try (PDDocument documento = PDDocument.load(arquivoPdf.toFile());
                 XSSFWorkbook livro = new XSSFWorkbook()) {

                PDFRenderer renderer = new PDFRenderer(documento);
                List<Atendimento> atendimentos = new ArrayList<>();
                List<String> textoGeral = new ArrayList<>();

                for (int pagina = 1; pagina <= documento.getNumberOfPages(); pagina++) {
                    BufferedImage imagem = renderer.renderImageWithDPI(pagina - 1, DPI, ImageType.RGB);
                    List<PalavraOcr> palavras = lerPalavras(tesseract, imagem);

                    List<Atendimento> daPagina = LeitorTabelaOcr.extrair(
                            palavras, pagina, imagem.getWidth());
                    if (!daPagina.isEmpty()) {
                        atendimentos.addAll(daPagina);
                    } else {
                        textoGeral.addAll(LeitorTabelaOcr.linhasTexto(palavras));
                    }
                }

                int linhas;
                if (!atendimentos.isEmpty()) {
                    ExtratorAtendimentosPdf.escrever(livro, atendimentos);
                    linhas = atendimentos.size();
                } else if (!textoGeral.isEmpty()) {
                    escreverTexto(livro, textoGeral);
                    linhas = textoGeral.size();
                } else {
                    throw new ConversaoException("O OCR não encontrou texto no PDF. "
                            + "Verifique a qualidade do documento ou use outro arquivo.");
                }

                Path pai = arquivoXlsx.toAbsolutePath().getParent();
                if (pai != null) {
                    Files.createDirectories(pai);
                }
                try (OutputStream saida = Files.newOutputStream(arquivoXlsx)) {
                    livro.write(saida);
                }

                return new ResultadoConversao(arquivoPdf, arquivoXlsx,
                        documento.getNumberOfPages(), 1, linhas);
            }
        } catch (InvalidPasswordException e) {
            throw new ConversaoException("O PDF está protegido por senha e não pode ser convertido.", e);
        } catch (TesseractException e) {
            throw new ConversaoException("Falha no OCR do PDF '" + arquivoPdf + "': " + e.getMessage(), e);
        } catch (LinkageError e) {
            throw new ConversaoException("O OCR não pôde ser iniciado neste sistema. "
                    + "Verifique se as bibliotecas nativas do Tesseract estão disponíveis.", e);
        } catch (IOException | RuntimeException e) {
            if (e instanceof ConversaoException conversao) {
                throw conversao;
            }
            throw new ConversaoException("Não foi possível aplicar OCR no PDF '" + arquivoPdf
                    + "': " + e.getMessage(), e);
        }
    }

    private static Tesseract criarTesseract() throws IOException {
        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(tessdata().toString());
        tesseract.setLanguage("por+eng");
        tesseract.setTessVariable("user_defined_dpi", String.valueOf(DPI));
        return tesseract;
    }

    private static List<PalavraOcr> lerPalavras(Tesseract tesseract, BufferedImage imagem)
            throws TesseractException {
        List<PalavraOcr> palavras = new ArrayList<>();
        for (Word palavra : tesseract.getWords(imagem, ITessAPI.TessPageIteratorLevel.RIL_WORD)) {
            String texto = palavra.getText();
            if (texto == null || texto.isBlank()) {
                continue;
            }
            Rectangle caixa = palavra.getBoundingBox();
            palavras.add(new PalavraOcr(texto, caixa.x, caixa.y, caixa.width, caixa.height));
        }
        return palavras;
    }

    private static synchronized Path tessdata() throws IOException {
        if (tessdataDir != null && Files.isDirectory(tessdataDir)) {
            return tessdataDir;
        }
        Path diretorio = Files.createTempDirectory("leituracsv-tessdata");
        diretorio.toFile().deleteOnExit();
        copiarRecurso("/tessdata/eng.traineddata", diretorio.resolve("eng.traineddata"));
        copiarRecurso("/tessdata/por.traineddata", diretorio.resolve("por.traineddata"));
        tessdataDir = diretorio;
        return diretorio;
    }

    private static void copiarRecurso(String recurso, Path destino) throws IOException {
        try (InputStream entrada = ConversorOcrPdf.class.getResourceAsStream(recurso)) {
            if (entrada == null) {
                throw new IOException("Recurso de OCR não encontrado: " + recurso);
            }
            Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
            destino.toFile().deleteOnExit();
        }
    }

    private static void escreverTexto(Workbook livro, List<String> linhas) {
        Sheet folha = livro.createSheet("Dados");
        CellStyle estiloCabecalho = criarEstiloCabecalho(livro);
        CellStyle estiloCorpo = criarEstiloCorpo(livro);
        int indice = 0;
        for (String linha : linhas) {
            Row row = folha.createRow(indice++);
            Cell celula = row.createCell(0);
            celula.setCellValue(linha);
            celula.setCellStyle(indice == 1 ? estiloCabecalho : estiloCorpo);
        }
        folha.createFreezePane(0, 1);
        folha.setColumnWidth(0, 120 * 256);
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
}
