package org.example.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtratorAtendimentosPdfTest {

    @TempDir
    Path tempDir;

    @Test
    void reconheceRelatorioSusESeparaPacienteExameConvenio() throws IOException {
        Path pdf = tempDir.resolve("sus.pdf");
        Path xlsx = tempDir.resolve("sus.xlsx");
        criarPdfSus(pdf);

        assertEquals(FormatoAtendimento.SUS, ExtratorAtendimentosPdf.detectar(pdf).orElseThrow());

        ResultadoConversao resultado = ConversorPdfXlsx.converter(pdf, xlsx);

        assertEquals(1, resultado.abas());
        assertEquals(2, resultado.linhas());

        try (InputStream entrada = Files.newInputStream(xlsx);
             XSSFWorkbook livro = new XSSFWorkbook(entrada)) {
            Sheet folha = livro.getSheet("Atendimentos");
            assertNotNull(folha);
            assertEquals("Paciente", texto(folha, 0, 0));
            assertEquals("Exame", texto(folha, 0, 1));
            assertEquals("Convenio", texto(folha, 0, 2));

            assertEquals("ANA PAULA SOUZA", texto(folha, 1, 0));
            assertEquals("HOLTER 24 HORAS", texto(folha, 1, 1));
            assertEquals("SUS", texto(folha, 1, 2));
            assertEquals("133", texto(folha, 1, 4));

            assertEquals("BRUNO CARVALHO", texto(folha, 2, 0));
            assertEquals("RADIOGRAFIA DE COLUNA LOMBAR", texto(folha, 2, 1));
            assertEquals("SUS", texto(folha, 2, 2));

            for (int coluna = 0; coluna < 8; coluna++) {
                assertBordas(folha, 0, coluna);
                assertBordas(folha, 1, coluna);
                assertBordas(folha, 2, coluna);
            }
        }
    }

    @Test
    void reconheceRecepcaoAgrupadaPorExameEUsuario() throws IOException {
        Path pdf = tempDir.resolve("sus-agrupado.pdf");
        Path xlsx = tempDir.resolve("sus-agrupado.xlsx");
        criarPdfSusAgrupado(pdf);

        assertEquals(FormatoAtendimento.SUS_AGRUPADO,
                ExtratorAtendimentosPdf.detectar(pdf).orElseThrow());

        ResultadoConversao resultado = ConversorPdfXlsx.converter(pdf, xlsx);
        assertEquals(1, resultado.abas());
        assertEquals(2, resultado.linhas());

        try (InputStream entrada = Files.newInputStream(xlsx);
             XSSFWorkbook livro = new XSSFWorkbook(entrada)) {
            Sheet folha = livro.getSheet("Atendimentos");
            assertEquals("LAZARO AVELINO SILVA MENDES", texto(folha, 1, 0));
            assertEquals("TESTE DE ESFORCO / TESTE ERGOMETRICO", texto(folha, 1, 1));
            assertEquals("SUS", texto(folha, 1, 2));
            assertEquals("24/11/2026", texto(folha, 1, 3));
            assertEquals("6159", texto(folha, 1, 4));
            assertEquals("43249", texto(folha, 1, 5));
            assertEquals("1", texto(folha, 1, 6));

            assertEquals("MARIA DE FATIMA DA SILVA", texto(folha, 2, 0));
            assertEquals("10/11/2026", texto(folha, 2, 3));
            assertEquals("510431", texto(folha, 2, 4));
        }
    }

    @Test
    void reconheceRelatorioRxESeparaColunas() throws IOException {
        Path pdf = tempDir.resolve("rx.pdf");
        Path xlsx = tempDir.resolve("rx.xlsx");
        criarPdfRx(pdf);

        assertEquals(FormatoAtendimento.RX, ExtratorAtendimentosPdf.detectar(pdf).orElseThrow());

        ResultadoConversao resultado = ConversorPdfXlsx.converter(pdf, xlsx);

        assertEquals(1, resultado.abas());
        assertEquals(2, resultado.linhas());

        try (InputStream entrada = Files.newInputStream(xlsx);
             XSSFWorkbook livro = new XSSFWorkbook(entrada)) {
            Sheet folha = livro.getSheet("Atendimentos");
            assertNotNull(folha);
            assertEquals("Paciente", texto(folha, 0, 0));
            assertEquals("Exame", texto(folha, 0, 1));
            assertEquals("Convenio", texto(folha, 0, 2));
            assertEquals("Data", texto(folha, 0, 3));

            assertEquals("CARLOS ALARCON SILVA CONCEICAO", texto(folha, 1, 0));
            assertEquals("TORAX", texto(folha, 1, 1));
            assertEquals("DX", texto(folha, 1, 2));
            assertEquals("08/06/2026", texto(folha, 1, 3));

            assertEquals("JUSCILENE SANTOS BARBOSA", texto(folha, 2, 0));
            assertEquals("COLUNA LOMBAR", texto(folha, 2, 1));
            assertEquals("2", texto(folha, 2, 4));
        }
    }

    private static void criarPdfSus(Path destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            PDPage pagina = new PDPage();
            documento.addPage(pagina);
            try (PDPageContentStream conteudo = new PDPageContentStream(documento, pagina)) {
                escrever(conteudo, 50, 720, "Recepção de Exames");
                escrever(conteudo, 50, 700, "Agrupamento = Usuário e Exame");
                escrever(conteudo, 50, 680, "Exame/Procedimento Quantidade");
                escrever(conteudo, 50, 650, "133 - ANA PAULA SOUZA  1");
                escrever(conteudo, 70, 630, "251 - HOLTER 24 HORAS  1");
                escrever(conteudo, 50, 600, "832 - BRUNO CARVALHO  1");
                escrever(conteudo, 70, 580, "110 - RADIOGRAFIA DE COLUNA LOMBAR  1");
            }
            documento.save(destino.toFile());
        }
    }

    private static void criarPdfSusAgrupado(Path destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            PDPage pagina = new PDPage();
            documento.addPage(pagina);
            try (PDPageContentStream conteudo = new PDPageContentStream(documento, pagina)) {
                escrever(conteudo, 50, 720, "Recepção de Exames");
                escrever(conteudo, 50, 700, "Agrupamento = Exame e Usuário e Data");
                escrever(conteudo, 50, 680, "QuantidadeDescrição do Procedimento");
                escrever(conteudo, 50, 650, "249 - TESTE DE ESFORCO / TESTE ERGOMETRICO  43");
                escrever(conteudo, 50, 630, "6159 - LAZARO AVELINO SILVA MENDES  1");
                escrever(conteudo, 50, 610, "24/11/2026  1");
                escrever(conteudo, 50, 590, "TESTE DE ESFORCO / TESTE ERGOMETRICO  1");
                escrever(conteudo, 50, 570, "510431 - MARIA DE FATIMA DA SILVA  1");
                escrever(conteudo, 50, 550, "10/11/2026  1");
                escrever(conteudo, 50, 530, "TESTE DE ESFORCO / TESTE ERGOMETRICO  1");
            }
            documento.save(destino.toFile());
        }
    }

    @Test
    void reconheceRecepcaoAgrupadaPorExameEUsuarioSemData() throws IOException {
        Path pdf = tempDir.resolve("sus-sem-data.pdf");
        Path xlsx = tempDir.resolve("sus-sem-data.xlsx");
        criarPdfSusAgrupadoSemData(pdf);

        assertEquals(FormatoAtendimento.SUS_AGRUPADO_SEM_DATA,
                ExtratorAtendimentosPdf.detectar(pdf).orElseThrow());

        ResultadoConversao resultado = ConversorPdfXlsx.converter(pdf, xlsx);
        assertEquals(1, resultado.abas());
        assertEquals(3, resultado.linhas());

        try (InputStream entrada = Files.newInputStream(xlsx);
             XSSFWorkbook livro = new XSSFWorkbook(entrada)) {
            Sheet folha = livro.getSheet("Atendimentos");
            assertEquals("GUSTAVO DE ALMEIDA SANTOS", texto(folha, 1, 0));
            assertEquals("RADIOGRAFIA DE CAVUM (LATERAL + HIRTZ)", texto(folha, 1, 1));
            assertEquals("SUS", texto(folha, 1, 2));
            assertEquals("", texto(folha, 1, 3));
            assertEquals("987673931", texto(folha, 1, 4));
            assertEquals("89", texto(folha, 1, 5));
            assertEquals("1", texto(folha, 1, 6));

            assertEquals("MARIA DA PURIFICACAO SOUZA SIMAS", texto(folha, 2, 0));
            assertEquals("RADIOGRAFIA DE CRANIO (PA + LATERAL)", texto(folha, 2, 1));
            assertEquals("511822125", texto(folha, 2, 4));
            assertEquals("93", texto(folha, 2, 5));

            assertEquals("MARCIA SOUSA CORREIA", texto(folha, 3, 0));
            assertEquals("987541467", texto(folha, 3, 4));
            assertEquals("93", texto(folha, 3, 5));
        }
    }

    private static void criarPdfSusAgrupadoSemData(Path destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            PDPage pagina = new PDPage();
            documento.addPage(pagina);
            try (PDPageContentStream conteudo = new PDPageContentStream(documento, pagina)) {
                escrever(conteudo, 50, 720, "Recepção de Exames");
                escrever(conteudo, 50, 700, "Agrupamento = Exame e Usuário");
                escrever(conteudo, 50, 680, "Descrição do Procedimento Quantidade");
                escrever(conteudo, 50, 650, "89 - RADIOGRAFIA DE CAVUM (LATERAL + HIRTZ) 1");
                escrever(conteudo, 70, 630, "987673931 - GUSTAVO DE ALMEIDA SANTOS 1");
                escrever(conteudo, 90, 610, "RADIOGRAFIA DE CAVUM (LATERAL + HIRTZ) 1");
                escrever(conteudo, 50, 580, "93 - RADIOGRAFIA DE CRANIO (PA + PERFIL) 2");
                escrever(conteudo, 70, 560, "511822125 - MARIA DA PURIFICACAO SOUZA SIMAS 1");
                escrever(conteudo, 90, 540, "RADIOGRAFIA DE CRANIO (PA + LATERAL) 1");
                escrever(conteudo, 70, 510, "987541467 - MARCIA SOUSA CORREIA 1");
                escrever(conteudo, 90, 490, "RADIOGRAFIA DE CRANIO (PA + LATERAL) 1");
            }
            documento.save(destino.toFile());
        }
    }

    @Test
    void reconheceRelatorioUnitRaioXComTodasAsLinhas() throws IOException {
        Path pdf = tempDir.resolve("unit-rx.pdf");
        Path xlsx = tempDir.resolve("unit-rx.xlsx");
        criarPdfUnitRx(pdf);

        assertEquals(FormatoAtendimento.RX_UNIT,
                ExtratorAtendimentosPdf.detectar(pdf).orElseThrow());

        ResultadoConversao resultado = ConversorPdfXlsx.converter(pdf, xlsx);
        assertEquals(1, resultado.abas());
        assertEquals(2, resultado.linhas());

        try (InputStream entrada = Files.newInputStream(xlsx);
             XSSFWorkbook livro = new XSSFWorkbook(entrada)) {
            Sheet folha = livro.getSheet("Atendimentos");
            assertEquals("EDITH MARIA DOS SANTOS MACHADO", texto(folha, 1, 0));
            assertEquals("Clavicula DAP", texto(folha, 1, 1));
            assertEquals("DX", texto(folha, 1, 2));
            assertEquals("06/10/2026", texto(folha, 1, 3));

            assertEquals("MARIA JOSE SANTANA SILVA", texto(folha, 2, 0));
            assertEquals("Umero EAP", texto(folha, 2, 1));
            assertEquals("19/10/2026", texto(folha, 2, 3));
        }
    }

    private static void criarPdfUnitRx(Path destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            PDPage pagina = new PDPage();
            documento.addPage(pagina);
            try (PDPageContentStream conteudo = new PDPageContentStream(documento, pagina)) {
                escrever(conteudo, 30, 730, "UNIT Raio-X — unit-rx — 11/2026");
                escrever(conteudo, 30, 710, "1.110 exame(s) — emitido em 10/12/2026");
                escrever(conteudo, 30, 680, "Competência");
                escrever(conteudo, 110, 680, "Paciente");
                escrever(conteudo, 310, 680, "Exame");
                escrever(conteudo, 430, 680, "Data realização");
                escrever(conteudo, 520, 680, "Categoria");
                escrever(conteudo, 570, 680, "Valor bruto");
                escrever(conteudo, 30, 650, "11/2026");
                escrever(conteudo, 110, 650, "EDITH MARIA DOS SANTOS MACHADO");
                escrever(conteudo, 310, 650, "Clavicula DAP");
                escrever(conteudo, 430, 650, "06/10/2026");
                escrever(conteudo, 520, 650, "DX");
                escrever(conteudo, 570, 650, "R$ 12,00");
                escrever(conteudo, 30, 620, "11/2026");
                escrever(conteudo, 110, 620, "MARIA JOSE SANTANA SILVA");
                escrever(conteudo, 310, 620, "Umero EAP");
                escrever(conteudo, 430, 620, "19/10/2026");
                escrever(conteudo, 520, 620, "DX");
                escrever(conteudo, 570, 620, "R$ 12,00");
            }
            documento.save(destino.toFile());
        }
    }

    private static void criarPdfRx(Path destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            PDPage pagina = new PDPage();
            documento.addPage(pagina);

            float[] colunas = {30, 90, 300, 420, 520, 600};
            String[][] dados = {
                    {"No", "NOME DO PACIENTE", "EXAME", "DATA REALIZACAO", "CONVENIO"},
                    {"1", "CARLOS ALARCON SILVA CONCEICAO", "TORAX", "08/06/2026", "DX"},
                    {"2", "JUSCILENE SANTOS BARBOSA", "COLUNA LOMBAR", "08/06/2026", "DX"}
            };

            try (PDPageContentStream conteudo = new PDPageContentStream(documento, pagina)) {
                float topo = 720;
                float base = topo - (dados.length * 30);
                for (int linha = 0; linha <= dados.length; linha++) {
                    float y = topo - (linha * 30);
                    conteudo.moveTo(colunas[0], y);
                    conteudo.lineTo(colunas[colunas.length - 1], y);
                    conteudo.stroke();
                }
                for (float x : colunas) {
                    conteudo.moveTo(x, base);
                    conteudo.lineTo(x, topo);
                    conteudo.stroke();
                }
                for (int linha = 0; linha < dados.length; linha++) {
                    for (int coluna = 0; coluna < dados[linha].length; coluna++) {
                        escrever(conteudo, colunas[coluna] + 4,
                                topo - (linha * 30) - 18, dados[linha][coluna]);
                    }
                }
            }
            documento.save(destino.toFile());
        }
    }

    private static void escrever(PDPageContentStream conteudo, float x, float y, String texto)
            throws IOException {
        conteudo.beginText();
        conteudo.setFont(PDType1Font.HELVETICA, 9);
        conteudo.newLineAtOffset(x, y);
        conteudo.showText(texto);
        conteudo.endText();
    }

    private static void assertBordas(Sheet folha, int linha, int coluna) {
        CellStyle estilo = folha.getRow(linha).getCell(coluna).getCellStyle();
        assertEquals(BorderStyle.THIN, estilo.getBorderTop(), "borda superior");
        assertEquals(BorderStyle.THIN, estilo.getBorderBottom(), "borda inferior");
        assertEquals(BorderStyle.THIN, estilo.getBorderLeft(), "borda esquerda");
        assertEquals(BorderStyle.THIN, estilo.getBorderRight(), "borda direita");
    }

    private static String texto(Sheet folha, int linha, int coluna) {
        if (folha.getRow(linha) == null || folha.getRow(linha).getCell(coluna) == null) {
            return null;
        }
        return folha.getRow(linha).getCell(coluna).getStringCellValue();
    }
}
