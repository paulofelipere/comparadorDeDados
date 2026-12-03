package org.example.relatorio;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.example.comparacao.ComparacaoMultipla;
import org.example.comparacao.ComparadorNomes;
import org.example.comparacao.ConsolidadoNomes;
import org.example.comparacao.ResultadoComparacao;
import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;
import org.example.modelo.TipoArquivo;
import org.example.texto.NormalizadorNome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportadorRelatorioSecoesTest {

    @TempDir
    Path diretorio;

    @Test
    void exportaSomenteAsAbasSelecionadasNoXlsx() throws IOException {
        Path destino = diretorio.resolve("selecionado.xlsx");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.IGUAIS, SecaoRelatorio.SOMENTE2));

        try (Workbook livro = WorkbookFactory.create(destino.toFile())) {
            assertEquals(2, livro.getNumberOfSheets());
            assertEquals("Nomes iguais", livro.getSheetName(0));
            assertEquals("Somente no arquivo 2", livro.getSheetName(1));
        }
    }

    @Test
    void exportacaoPadraoContinuaComTodasAsAbas() throws IOException {
        Path destino = diretorio.resolve("completo.xlsx");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80);

        try (Workbook livro = WorkbookFactory.create(destino.toFile())) {
            assertEquals(List.of("Resumo", "Nomes iguais", "Conferência de exames",
                            "Convênios", "Somente no arquivo 1", "Somente no arquivo 2",
                            "Nomes semelhantes", "Nomes duplicados"),
                    java.util.stream.IntStream.range(0, livro.getNumberOfSheets())
                            .mapToObj(livro::getSheetName)
                            .toList());

            Sheet iguais = livro.getSheet("Nomes iguais");
            for (int coluna = 0; coluna < 10; coluna++) {
                assertBordas(iguais.getRow(0).getCell(coluna));
            }
            assertBordas(iguais.getRow(1).getCell(0));
            assertBordas(iguais.getRow(1).getCell(9));

            Sheet resumo = livro.getSheet("Resumo");
            for (int coluna = 0; coluna < 8; coluna++) {
                assertBordas(resumo.getRow(3).getCell(coluna));
            }
        }
    }

    @Test
    void htmlIncluiApenasAsSecoesSelecionadas() throws IOException {
        Path destino = diretorio.resolve("selecionado.html");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.IGUAIS));

        String html = Files.readString(destino, StandardCharsets.UTF_8);
        assertTrue(html.contains("Nomes iguais e exames/convênios"));
        assertFalse(html.contains("Somente no arquivo 1"));
        assertFalse(html.contains("Somente no arquivo 2"));
        assertFalse(html.contains("Nomes semelhantes"));
        assertFalse(html.contains("Duplicados no arquivo"));
        assertFalse(html.contains("Conferência de exames"));
    }

    @Test
    void csvIncluiApenasOsTiposSelecionados() throws IOException {
        Path destino = diretorio.resolve("selecionado.csv");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.SOMENTE1));

        String csv = Files.readString(destino, StandardCharsets.UTF_8);
        assertTrue(csv.contains("SOMENTE_ARQUIVO_1"));
        assertFalse(csv.contains("SOMENTE_ARQUIVO_2"));
        assertFalse(csv.contains("SEMELHANTE"));
        assertFalse(csv.contains("DUPLICADO_ARQUIVO"));
        assertFalse(csv.contains("IGUAL,"));
    }

    @Test
    void exportaConsolidadoComExamesEmLinhasSeparadas() throws IOException {
        Path destino = diretorio.resolve("consolidado.xlsx");
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"},
                new String[]{"Ana Paula", "RX TORAX", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "MAMOGRAFIA", "DX"});
        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(primeiro, segundo);

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.CONSOLIDADO), consolidado,
                Map.of(SecaoRelatorio.CONSOLIDADO, "Consolidado"));

        try (Workbook livro = WorkbookFactory.create(destino.toFile())) {
            assertEquals(1, livro.getNumberOfSheets());
            assertEquals("Consolidado", livro.getSheetName(0));
            Sheet aba = livro.getSheetAt(0);
            Row cabecalho = aba.getRow(0);
            assertEquals("Nome", cabecalho.getCell(0).getStringCellValue());
            assertEquals("Exames", cabecalho.getCell(1).getStringCellValue());

            assertEquals("Ana Paula", aba.getRow(1).getCell(0).getStringCellValue());
            assertEquals("HEMOGRAMA", aba.getRow(1).getCell(1).getStringCellValue());
            assertEquals("RX TORAX", aba.getRow(2).getCell(1).getStringCellValue());
            assertEquals("MAMOGRAFIA", aba.getRow(3).getCell(1).getStringCellValue());
            assertTrue(aba.getNumMergedRegions() >= 1);

            XSSFCellStyle estiloPrimeiro = (XSSFCellStyle) aba.getRow(1).getCell(1).getCellStyle();
            XSSFCellStyle estiloSegundo = (XSSFCellStyle) aba.getRow(2).getCell(1).getCellStyle();
            XSSFCellStyle estiloTerceiro = (XSSFCellStyle) aba.getRow(3).getCell(1).getCellStyle();
            assertEquals(FillPatternType.SOLID_FOREGROUND, estiloPrimeiro.getFillPattern());
            assertEquals("BFDBFE", rgb(estiloPrimeiro.getFillForegroundXSSFColor()));
            assertEquals("BFDBFE", rgb(estiloSegundo.getFillForegroundXSSFColor()));
            assertEquals("BBF7D0", rgb(estiloTerceiro.getFillForegroundXSSFColor()));
            assertTrue(aba.getRow(5).getCell(0).getStringCellValue()
                    .contains("Legenda das cores"));

            assertBordas(aba.getRow(0).getCell(0));
            assertBordas(aba.getRow(1).getCell(1));
            assertBordas(aba.getRow(2).getCell(0));
        }
    }

    @Test
    void htmlDoConsolidadoUsaAsCoresDosArquivos() throws IOException {
        Path destino = diretorio.resolve("consolidado.html");
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"},
                new String[]{"Ana Paula", "RX TORAX", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "MAMOGRAFIA", "DX"});
        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(primeiro, segundo);

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.CONSOLIDADO), consolidado,
                Map.of(SecaoRelatorio.CONSOLIDADO, "Consolidado"));

        String html = Files.readString(destino, StandardCharsets.UTF_8);
        assertTrue(html.contains("Cor dos exames por arquivo"));
        assertTrue(html.contains("background-color:#BFDBFE"));
        assertTrue(html.contains("background-color:#BBF7D0"));
        assertTrue(html.contains("HEMOGRAMA"));
        assertTrue(html.contains("MAMOGRAFIA"));
    }

    @Test
    void exportaConveniosNoXlsx() throws IOException {
        Path destino = diretorio.resolve("convenios.xlsx");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.CONVENIOS));

        try (Workbook livro = WorkbookFactory.create(destino.toFile())) {
            assertEquals(1, livro.getNumberOfSheets());
            assertEquals("Convênios", livro.getSheetName(0));
            Sheet aba = livro.getSheetAt(0);
            Row cabecalho = aba.getRow(0);
            assertEquals("Nome", cabecalho.getCell(0).getStringCellValue());
            assertTrue(cabecalho.getCell(1).getStringCellValue().startsWith("Exames — "));
            assertTrue(cabecalho.getCell(2).getStringCellValue().startsWith("Convênio — "));
            assertTrue(cabecalho.getCell(3).getStringCellValue().startsWith("Exames — "));
            assertTrue(cabecalho.getCell(4).getStringCellValue().startsWith("Convênio — "));
            assertEquals(5, aba.getLastRowNum());

            boolean encontrouAna = false;
            for (int linha = 1; linha <= aba.getLastRowNum(); linha++) {
                Row item = aba.getRow(linha);
                if ("Ana Paula".equals(item.getCell(0).getStringCellValue())) {
                    encontrouAna = true;
                    assertEquals("HEMOGRAMA", item.getCell(1).getStringCellValue());
                    assertEquals("SUS", item.getCell(2).getStringCellValue());
                    assertEquals("RX TORAX", item.getCell(3).getStringCellValue());
                    assertEquals("SUS", item.getCell(4).getStringCellValue());
                }
            }
            assertTrue(encontrouAna);
        }
    }

    @Test
    void csvIncluiConveniosQuandoSelecionados() throws IOException {
        Path destino = diretorio.resolve("convenios.csv");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.CONVENIOS));

        String csv = Files.readString(destino, StandardCharsets.UTF_8);
        assertTrue(csv.contains("CONVENIO"));
        assertTrue(csv.contains("Ana Paula"));
        assertTrue(csv.contains("HEMOGRAMA"));
        assertFalse(csv.contains("IGUAL,"));
        assertFalse(csv.contains("SOMENTE_ARQUIVO"));
    }

    @Test
    void htmlIncluiConveniosQuandoSelecionados() throws IOException {
        Path destino = diretorio.resolve("convenios.html");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.CONVENIOS));

        String html = Files.readString(destino, StandardCharsets.UTF_8);
        assertTrue(html.contains("Convênios"));
        assertTrue(html.contains("Ana Paula"));
        assertTrue(html.contains("Convênio — "));
        assertTrue(html.contains("Exames — "));
        assertTrue(html.contains("HEMOGRAMA"));
    }

    @Test
    void textoIncluiConveniosQuandoSelecionados() throws IOException {
        Path destino = diretorio.resolve("convenios.txt");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.CONVENIOS));

        String texto = Files.readString(destino, StandardCharsets.UTF_8);
        assertTrue(texto.contains("CONVÊNIOS DOS PACIENTES"));
        assertTrue(texto.contains("Ana Paula"));
        assertTrue(texto.contains("Exames 1: HEMOGRAMA"));
    }

    private static void assertBordas(Cell celula) {
        CellStyle estilo = celula.getCellStyle();
        assertEquals(BorderStyle.THIN, estilo.getBorderTop(), "borda superior");
        assertEquals(BorderStyle.THIN, estilo.getBorderBottom(), "borda inferior");
        assertEquals(BorderStyle.THIN, estilo.getBorderLeft(), "borda esquerda");
        assertEquals(BorderStyle.THIN, estilo.getBorderRight(), "borda direita");
    }

    private static String rgb(XSSFColor cor) {
        byte[] valores = cor.getRGB();
        return String.format("%02X%02X%02X",
                valores[valores.length - 3] & 0xFF,
                valores[valores.length - 2] & 0xFF,
                valores[valores.length - 1] & 0xFF);
    }

    @Test
    void usaOsNomesDasAbasNoXlsx() throws IOException {
        Path destino = diretorio.resolve("nomes.xlsx");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.SOMENTE1, SecaoRelatorio.SOMENTE2), null,
                Map.of(SecaoRelatorio.SOMENTE1, "Só no Resultado anterior",
                        SecaoRelatorio.SOMENTE2, "Só no arquivo novo"));

        try (Workbook livro = WorkbookFactory.create(destino.toFile())) {
            assertEquals("Só no Resultado anterior", livro.getSheetName(0));
            assertEquals("Só no arquivo novo", livro.getSheetName(1));
        }
    }

    @Test
    void exportaAbaResultadoFinal() throws IOException {
        Path destino = diretorio.resolve("resultado-final.xlsx");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80,
                EnumSet.of(SecaoRelatorio.RESULTADO_FINAL), null,
                Map.of(SecaoRelatorio.RESULTADO_FINAL, "Resultado final"));

        try (Workbook livro = WorkbookFactory.create(destino.toFile())) {
            assertEquals(1, livro.getNumberOfSheets());
            assertEquals("Resultado final", livro.getSheetName(0));
            Sheet aba = livro.getSheetAt(0);
            assertEquals("Motivo", aba.getRow(0).getCell(0).getStringCellValue());
            assertTrue(aba.getLastRowNum() >= 1);
        }
    }

    private static ComparacaoMultipla comparacao() {
        FonteNomes primeiro = fonte("primeiro.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"},
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"},
                new String[]{"Bruno Lima", "RX TORAX", "SUS"},
                new String[]{"Lucas Pereira", "RX TORAX", "SUS"});
        FonteNomes segundo = fonte("segundo.csv",
                new String[]{"Ana Paula", "RX TORAX", "SUS"},
                new String[]{"Carla Souza", "MAMOGRAFIA", "DX"},
                new String[]{"Lucas Pereia", "RX TORAX", "SUS"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true)
                .comparar(primeiro, segundo);
        return new ComparacaoMultipla(List.of(resultado), List.of());
    }

    private static FonteNomes fonte(String arquivo, String[]... dados) {
        Path caminho = Path.of(arquivo);
        List<RegistroNome> registros = new ArrayList<>();
        int linha = 2;
        for (String[] dado : dados) {
            registros.add(new RegistroNome(dado[0], NormalizadorNome.normalizar(dado[0]),
                    linha++, dado[1], dado[2], ""));
        }
        return new FonteNomes(caminho, TipoArquivo.CSV, null, "", "coluna 1", registros);
    }
}
