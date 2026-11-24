package org.example.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ConversorPdfXlsxTest {

    @TempDir
    Path tempDir;

    @Test
    void convertePaginasEmUmaUnicaAbaContinua() throws IOException {
        Path pdf = tempDir.resolve("tabela.pdf");
        Path xlsx = tempDir.resolve("tabela.xlsx");
        criarPdfComDuasPaginas(pdf);

        ResultadoConversao resultado = ConversorPdfXlsx.converter(pdf, xlsx);

        assertEquals(2, resultado.paginas());
        assertEquals(1, resultado.abas());
        assertTrue(resultado.linhas() >= 5);
        assertTrue(Files.exists(xlsx));

        try (InputStream entrada = Files.newInputStream(xlsx);
             XSSFWorkbook livro = new XSSFWorkbook(entrada)) {
            assertEquals(1, livro.getNumberOfSheets());
            Sheet folha = livro.getSheet("Dados");
            assertNotNull(folha);

            assertEquals("Nome", texto(folha, 0, 0));
            assertEquals("Ana Paula", valor(folha, "Ana Paula").getCell(0).getStringCellValue());
            assertEquals("Bruno Carvalho", valor(folha, "Bruno Carvalho").getCell(0).getStringCellValue());
            Row carla = valor(folha, "Carla Mendes");
            assertEquals("41", carla.getCell(1).getStringCellValue());
            assertEquals("Curitiba", carla.getCell(2).getStringCellValue());
            assertEquals("Diego Fernandes", valor(folha, "Diego Fernandes").getCell(0).getStringCellValue());

            int cabecalhos = 0;
            for (Row linha : folha) {
                if ("Nome".equals(texto(linha, 0))) {
                    cabecalhos++;
                }
            }
            assertEquals(1, cabecalhos, "O cabeçalho repetido entre páginas deve ser removido");
        }
    }

    @Test
    void derivaNomeDoArquivoDeSaida() {
        assertEquals(Path.of("relatorio.xlsx"),
                ConversorPdfXlsx.saidaPadrao(Path.of("relatorio.pdf")));
        assertEquals(Path.of("pasta", "dados.xlsx"),
                ConversorPdfXlsx.saidaPadrao(Path.of("pasta", "dados.pdf")));
    }

    private static void criarPdfComDuasPaginas(Path destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            desenharTabela(documento, new String[][]{
                    {"Nome", "Idade", "Cidade"},
                    {"Ana Paula", "30", "São Paulo"},
                    {"Bruno Carvalho", "25", "Recife"}
            });
            desenharTabela(documento, new String[][]{
                    {"Nome", "Idade", "Cidade"},
                    {"Carla Mendes", "41", "Curitiba"},
                    {"Diego Fernandes", "34", "Salvador"}
            });
            documento.save(destino.toFile());
        }
    }

    private static void desenharTabela(PDDocument documento, String[][] dados) throws IOException {
        PDPage pagina = new PDPage();
        documento.addPage(pagina);

        float x1 = 50;
        float x2 = 220;
        float x3 = 390;
        float x4 = 540;
        float topo = 700;
        float base = topo - (dados.length * 30);

        try (PDPageContentStream conteudo = new PDPageContentStream(documento, pagina)) {
            for (int linha = 0; linha <= dados.length; linha++) {
                float y = topo - (linha * 30);
                conteudo.moveTo(x1, y);
                conteudo.lineTo(x4, y);
                conteudo.stroke();
            }
            for (float x : new float[]{x1, x2, x3, x4}) {
                conteudo.moveTo(x, base);
                conteudo.lineTo(x, topo);
                conteudo.stroke();
            }
            for (int linha = 0; linha < dados.length; linha++) {
                for (int coluna = 0; coluna < dados[linha].length; coluna++) {
                    escrever(conteudo, new float[]{x1, x2, x3}[coluna] + 6,
                            topo - (linha * 30) - 18, dados[linha][coluna]);
                }
            }
        }
    }

    private static void escrever(PDPageContentStream conteudo, float x, float y, String texto)
            throws IOException {
        conteudo.beginText();
        conteudo.setFont(PDType1Font.HELVETICA, 12);
        conteudo.newLineAtOffset(x, y);
        conteudo.showText(texto);
        conteudo.endText();
    }

    private static Row valor(Sheet folha, String procurado) {
        for (Row linha : folha) {
            if (procurado.equals(texto(linha, 0))) {
                return linha;
            }
        }
        fail("Linha não encontrada: " + procurado);
        return null;
    }

    private static String texto(Sheet folha, int linha, int coluna) {
        Row row = folha.getRow(linha);
        return row == null ? null : texto(row, coluna);
    }

    private static String texto(Row linha, int coluna) {
        if (linha == null || linha.getCell(coluna) == null) {
            return null;
        }
        return linha.getCell(coluna).getStringCellValue();
    }
}
