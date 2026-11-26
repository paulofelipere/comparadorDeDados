package org.example.relatorio;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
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
            assertEquals("Iguais", livro.getSheetName(0));
            assertEquals("Somente no arquivo 2", livro.getSheetName(1));
        }
    }

    @Test
    void exportacaoPadraoContinuaComTodasAsAbas() throws IOException {
        Path destino = diretorio.resolve("completo.xlsx");

        ExportadorRelatorio.exportar(comparacao(), destino, 0.80);

        try (Workbook livro = WorkbookFactory.create(destino.toFile())) {
            assertEquals(List.of("Resumo", "Iguais", "Conferência de exames",
                            "Somente no arquivo 1", "Somente no arquivo 2", "Semelhantes",
                            "Duplicados"),
                    java.util.stream.IntStream.range(0, livro.getNumberOfSheets())
                            .mapToObj(livro::getSheetName)
                            .toList());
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
            Row cabecalho = livro.getSheetAt(0).getRow(0);
            assertEquals("Nome", cabecalho.getCell(0).getStringCellValue());
            assertEquals("Exames", cabecalho.getCell(1).getStringCellValue());
            Row primeiraLinha = livro.getSheetAt(0).getRow(1);
            assertTrue(primeiraLinha.getCell(1).getStringCellValue().contains("\n"));
            assertTrue(primeiraLinha.getCell(1).getStringCellValue().contains("HEMOGRAMA"));
            assertTrue(primeiraLinha.getCell(1).getStringCellValue().contains("RX TORAX"));
        }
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
