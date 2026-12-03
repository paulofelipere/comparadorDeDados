package org.example;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AplicacaoTest {

    @TempDir
    Path tempDir;

    @Test
    void comparaArquivosComDiferencasConhecidas() throws IOException {
        Path primeiro = tempDir.resolve("pessoas1.csv");
        Path segundo = tempDir.resolve("pessoas2.xlsx");
        criarParComDiferencas(primeiro, segundo);
        Path relatorio = tempDir.resolve("relatorio.html");

        Resultado resultado = executar(
                primeiro.toString(),
                segundo.toString(),
                "--relatorio", relatorio.toString(),
                "--mostrar-iguais");

        assertEquals(1, resultado.codigo());
        assertTrue(resultado.saida().contains("FORAM ENCONTRADAS DIFERENÇAS"));
        assertTrue(resultado.saida().contains("Rafael Teixeira"));
        assertTrue(resultado.saida().contains("Renata Cardoso"));
        assertTrue(resultado.saida().contains("Lucas Pereia"));
        assertTrue(resultado.saida().contains("José da Silva"));
        assertTrue(resultado.saida().contains("Relatório salvo em"));
        assertTrue(Files.exists(relatorio));

        String html = ler(relatorio);
        assertTrue(html.contains("Foram encontradas diferenças"));
        assertTrue(html.contains("Rafael Teixeira"));
    }

    @Test
    void arquivosIguaisRetornamCodigoZero() throws IOException {
        Path csv = tempDir.resolve("iguais.csv");
        Files.writeString(csv, "nome\nAna Paula\nBruno Carvalho\n", StandardCharsets.UTF_8);
        Path xlsx = tempDir.resolve("iguais.xlsx");
        criarPlanilha(xlsx, "Ana Paula", "Bruno Carvalho");

        Resultado resultado = executar(csv.toString(), xlsx.toString());

        assertEquals(0, resultado.codigo());
        assertTrue(resultado.saida().contains("NENHUMA DIFERENÇA ENCONTRADA"));
    }

    @Test
    void relatorioCsvEhGerado() throws IOException {
        Path primeiro = tempDir.resolve("pessoas1.csv");
        Path segundo = tempDir.resolve("pessoas2.xlsx");
        criarParComDiferencas(primeiro, segundo);
        Path relatorio = tempDir.resolve("relatorio.csv");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--relatorio", relatorio.toString());

        assertEquals(1, resultado.codigo());
        assertTrue(Files.exists(relatorio));
        String conteudo = ler(relatorio);
        assertTrue(conteudo.contains("IGUAL_GRAFIA_DIFERENTE"));
        assertTrue(conteudo.contains("SOMENTE_ARQUIVO_1"));
        assertTrue(conteudo.contains("SEMELHANTE"));
        assertTrue(conteudo.contains("DUPLICADO_ARQUIVO_1"));
        assertTrue(conteudo.contains("similaridade,data"));
    }

    @Test
    void relatorioXlsxEhGeradoComUmaAbaPorCategoria() throws IOException {
        Path primeiro = tempDir.resolve("xlsx1.csv");
        Path segundo = tempDir.resolve("xlsx2.csv");
        Files.writeString(primeiro, """
                Paciente;Exame;Convenio;Data
                Ana Paula;HOLTER 24 HORAS;SUS;25/08/2026
                Bruno Carvalho;RADIOGRAFIA DE TORAX;SUS;25/08/2026
                """, StandardCharsets.UTF_8);
        Files.writeString(segundo, """
                Paciente;Exame;Convenio;Data
                Ana Paula;HOLTER 24 HORAS;SUS;25/08/2026
                Bruno Carvalho;RADIOGRAFIA DE COLUNA;SUS;03/09/2026
                """, StandardCharsets.UTF_8);
        Path relatorio = tempDir.resolve("relatorio.xlsx");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--relatorio", relatorio.toString());

        assertEquals(1, resultado.codigo());
        assertTrue(Files.exists(relatorio));
        try (XSSFWorkbook livro = new XSSFWorkbook(Files.newInputStream(relatorio))) {
            assertEquals(8, livro.getNumberOfSheets());
            assertEquals("Resumo", livro.getSheetName(0));
            assertEquals("Nomes iguais", livro.getSheetName(1));
            assertEquals("Conferência de exames", livro.getSheetName(2));
            assertEquals("Convênios", livro.getSheetName(3));
            assertEquals("Somente no arquivo 1", livro.getSheetName(4));
            assertEquals("Somente no arquivo 2", livro.getSheetName(5));
            assertEquals("Nomes semelhantes", livro.getSheetName(6));
            assertEquals("Nomes duplicados", livro.getSheetName(7));

            Sheet iguais = livro.getSheet("Nomes iguais");
            assertEquals("Nome — xlsx1", iguais.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Data", iguais.getRow(0).getCell(9).getStringCellValue());
            assertEquals("25/08/2026", iguais.getRow(1).getCell(9).getStringCellValue());

            Sheet conferencia = livro.getSheet("Conferência de exames");
            assertEquals("Nome", conferencia.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Data", conferencia.getRow(0).getCell(4).getStringCellValue());
            assertTrue(conferencia.getLastRowNum() >= 1);
        }
    }

    @Test
    void relatorioXlsxMultiploIncluiColunaComparacao() throws IOException {
        Path primeiro = tempDir.resolve("m1.xlsx");
        Path segundo = tempDir.resolve("m2.xlsx");
        criarPlanilhaMultiAbas(primeiro,
                "Turma A", new String[]{"Ana Paula", "Bruno Carvalho"},
                "Turma B", new String[]{"Carla Mendes", "Diego Fernandes"});
        criarPlanilhaMultiAbas(segundo,
                "Sala 1", new String[]{"Ana Paula", "Renata Cardoso"},
                "Sala 2", new String[]{"Carla Mendes", "Diego Fernandes"});
        Path relatorio = tempDir.resolve("multiplo.xlsx");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--todas-abas", "--relatorio", relatorio.toString());

        assertEquals(1, resultado.codigo());
        try (XSSFWorkbook livro = new XSSFWorkbook(Files.newInputStream(relatorio))) {
            Sheet iguais = livro.getSheet("Nomes iguais");
            assertEquals("Comparação", iguais.getRow(0).getCell(0).getStringCellValue());
            assertTrue(iguais.getLastRowNum() >= 1);

            Sheet resumo = livro.getSheet("Resumo");
            assertTrue(resumo.getLastRowNum() >= 3);
            assertEquals("Comparação", resumo.getRow(3).getCell(0).getStringCellValue());
        }
    }

    @Test
    void relatorioCsvNeutralizaInjecaoDeFormula() throws IOException {
        Path primeiro = tempDir.resolve("formula1.csv");
        Path segundo = tempDir.resolve("formula2.csv");
        Files.writeString(primeiro, """
                Paciente;Exame;Convenio
                =1+1;HEMOGRAMA;SUS
                """, StandardCharsets.UTF_8);
        Files.writeString(segundo, """
                Paciente;Exame;Convenio
                Ana Paula;HEMOGRAMA;SUS
                """, StandardCharsets.UTF_8);
        Path relatorio = tempDir.resolve("formula.csv");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--relatorio", relatorio.toString());

        assertEquals(1, resultado.codigo());
        assertTrue(ler(relatorio).contains("'=1+1"));
    }

    @Test
    void relatorioCsvNeutralizaFormulaComEspacosETabulacao() throws IOException {
        Path primeiro = tempDir.resolve("formula-espacos1.csv");
        Path segundo = tempDir.resolve("formula-espacos2.csv");
        Files.writeString(primeiro, """
                Paciente;Exame;Convenio
                Ana Paula; =1+1;SUS
                Bia Souza;\t@SUM(A1);SUS
                Caio Lima;+1+1;SUS
                """, StandardCharsets.UTF_8);
        Files.writeString(segundo, """
                Paciente;Exame;Convenio
                Ana Paula;HEMOGRAMA;SUS
                """, StandardCharsets.UTF_8);
        Path relatorio = tempDir.resolve("formula-espacos.csv");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--relatorio", relatorio.toString());

        assertEquals(1, resultado.codigo());
        String csv = ler(relatorio);
        assertTrue(csv.contains("'=1+1"));
        assertTrue(csv.contains("'@SUM(A1)"));
        assertTrue(csv.contains("'+1+1"));
    }

    @Test
    void relatorioHtmlEscapaConteudoDoArquivo() throws IOException {
        Path primeiro = tempDir.resolve("html1.csv");
        Path segundo = tempDir.resolve("html2.csv");
        Files.writeString(primeiro, """
                Paciente;Exame;Convenio
                <script>alert(1)</script>;HEMOGRAMA;SUS
                """, StandardCharsets.UTF_8);
        Files.writeString(segundo, """
                Paciente;Exame;Convenio
                Ana Paula;HEMOGRAMA;SUS
                """, StandardCharsets.UTF_8);
        Path relatorio = tempDir.resolve("seguro.html");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--relatorio", relatorio.toString(), "--mostrar-iguais");

        assertEquals(1, resultado.codigo());
        String html = ler(relatorio);
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertFalse(html.contains("<script>alert(1)</script>"));
        assertTrue(html.contains("Content-Security-Policy"));
    }

    @Test
    void relatorioHtmlDetalhaOMotivoDaDiferenca() throws IOException {
        Path primeiro = tempDir.resolve("situacao1.csv");
        Path segundo = tempDir.resolve("situacao2.csv");
        Files.writeString(primeiro, """
                Paciente;Exame;Convenio
                Ana Paula;HEMOGRAMA;SUS
                """, StandardCharsets.UTF_8);
        Files.writeString(segundo, """
                Paciente;Exame;Convenio
                Ana Paula;RX TORAX;SUS
                """, StandardCharsets.UTF_8);
        Path relatorio = tempDir.resolve("situacao.html");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--relatorio", relatorio.toString());

        assertEquals(1, resultado.codigo());
        assertTrue(ler(relatorio).contains("Exames diferentes"));
    }

    @Test
    void comparaDoisArquivosCsv() throws IOException {
        Path primeiro = tempDir.resolve("lista1.csv");
        Path segundo = tempDir.resolve("lista2.csv");
        Files.writeString(primeiro, "nome\nAna Paula\nBruno Carvalho\nCarla Mendes\n",
                StandardCharsets.UTF_8);
        Files.writeString(segundo, "nome\nAna Paula\nBruno Carvalho\nRenata Cardoso\n",
                StandardCharsets.UTF_8);

        Resultado resultado = executar(primeiro.toString(), segundo.toString());

        assertEquals(1, resultado.codigo());
        assertTrue(resultado.saida().contains("Arquivo 1 (CSV)"));
        assertTrue(resultado.saida().contains("Arquivo 2 (CSV)"));
        assertTrue(resultado.saida().contains("SOMENTE NO ARQUIVO 1"));
        assertTrue(resultado.saida().contains("Carla Mendes"));
        assertTrue(resultado.saida().contains("SOMENTE NO ARQUIVO 2"));
        assertTrue(resultado.saida().contains("Renata Cardoso"));
    }

    @Test
    void comparaDuasPlanilhasXlsx() throws IOException {
        Path primeiro = tempDir.resolve("planilha1.xlsx");
        Path segundo = tempDir.resolve("planilha2.xlsx");
        criarPlanilha(primeiro, "Ana Paula", "Bruno Carvalho", "Carla Mendes");
        criarPlanilha(segundo, "Ana Paula", "Bruno Carvalho", "Renata Cardoso");

        Resultado resultado = executar(primeiro.toString(), segundo.toString());

        assertEquals(1, resultado.codigo());
        assertTrue(resultado.saida().contains("Arquivo 1 (XLSX)"));
        assertTrue(resultado.saida().contains("Arquivo 2 (XLSX)"));
        assertTrue(resultado.saida().contains("Carla Mendes"));
        assertTrue(resultado.saida().contains("Renata Cardoso"));
    }

    @Test
    void permiteInformarTipoQuandoExtensaoNaoAjuda() throws IOException {
        Path primeiro = tempDir.resolve("dados1.dat");
        Path segundo = tempDir.resolve("dados2.dat");
        String conteudo = "nome\nAna Paula\nBruno Carvalho\n";
        Files.writeString(primeiro, conteudo, StandardCharsets.UTF_8);
        Files.writeString(segundo, conteudo, StandardCharsets.UTF_8);

        Resultado semTipo = executar(primeiro.toString(), segundo.toString());
        assertEquals(2, semTipo.codigo());
        assertTrue(semTipo.erro().contains("Não foi possível identificar o tipo do arquivo 1"));

        Resultado comTipo = executar(primeiro.toString(), segundo.toString(),
                "--tipo1", "csv", "--tipo2", "csv");
        assertEquals(0, comTipo.codigo());
        assertTrue(comTipo.saida().contains("NENHUMA DIFERENÇA ENCONTRADA"));
    }

    @Test
    void comparaTodasAsAbasDeDuasPlanilhas() throws IOException {
        Path primeiro = tempDir.resolve("multi1.xlsx");
        Path segundo = tempDir.resolve("multi2.xlsx");
        criarPlanilhaMultiAbas(primeiro,
                "Clientes", new String[]{"Ana Paula", "Bruno Carvalho"},
                "Fornecedores", new String[]{"Carlos Lima", "Daniela Souza"});
        criarPlanilhaMultiAbas(segundo,
                "Clientes", new String[]{"Ana Paula", "Carla Mendes"},
                "Fornecedores", new String[]{"Carlos Lima", "Daniela Souza"},
                "Vendas", new String[]{"Fernanda Lima"});
        Path relatorio = tempDir.resolve("multi.html");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--todas-abas", "--relatorio", relatorio.toString());

        assertEquals(1, resultado.codigo());
        assertTrue(resultado.saida().contains("COMPARAÇÃO DE NOMES"));
        assertTrue(resultado.saida().contains("Comparações: 2"));
        assertTrue(resultado.saida().contains("Clientes"));
        assertTrue(resultado.saida().contains("Fornecedores"));
        assertTrue(resultado.saida().contains("Bruno Carvalho"));
        assertTrue(resultado.saida().contains("Carla Mendes"));
        assertTrue(resultado.saida().contains("1 DE 2 COMPARAÇÃO(ÕES) COM DIFERENÇAS"));
        assertTrue(resultado.saida().contains("AVISOS"));
        assertTrue(resultado.saida().contains("Vendas"));
        assertTrue(Files.exists(relatorio));
        String html = ler(relatorio);
        assertTrue(html.contains("Resumo geral das comparações"));
        assertTrue(html.contains("Clientes x Clientes"));
        assertTrue(html.contains("Fornecedores x Fornecedores"));
        assertTrue(html.contains("Avisos"));
    }

    @Test
    void pareiaAbasComNomesDiferentesPelaOrdem() throws IOException {
        Path primeiro = tempDir.resolve("turmas1.xlsx");
        Path segundo = tempDir.resolve("turmas2.xlsx");
        criarPlanilhaMultiAbas(primeiro,
                "Turma A", new String[]{"Ana Paula", "Bruno Carvalho"},
                "Turma B", new String[]{"Carla Mendes", "Diego Fernandes"});
        criarPlanilhaMultiAbas(segundo,
                "Sala 1", new String[]{"Ana Paula", "Renata Cardoso"},
                "Sala 2", new String[]{"Carla Mendes", "Diego Fernandes"});

        Resultado resultado = executar(primeiro.toString(), segundo.toString(), "--todas-abas");

        assertEquals(1, resultado.codigo());
        assertTrue(resultado.saida().contains("Turma A x Sala 1"));
        assertTrue(resultado.saida().contains("Turma B x Sala 2"));
        assertTrue(resultado.saida().contains("Renata Cardoso"));
    }

    @Test
    void comparaCsvComTodasAsAbasDeUmaPlanilha() throws IOException {
        Path csv = tempDir.resolve("lista.csv");
        Files.writeString(csv, "nome\nAna Paula\nBruno Carvalho\n", StandardCharsets.UTF_8);
        Path planilha = tempDir.resolve("abas.xlsx");
        criarPlanilhaMultiAbas(planilha,
                "Turma A", new String[]{"Ana Paula", "Carla Mendes"},
                "Turma B", new String[]{"Bruno Carvalho", "Diego Fernandes"});

        Resultado resultado = executar(csv.toString(), planilha.toString(), "--todas-abas");

        assertEquals(1, resultado.codigo());
        assertTrue(resultado.saida().contains("CSV x Turma A"));
        assertTrue(resultado.saida().contains("CSV x Turma B"));
        assertTrue(resultado.saida().contains("Carla Mendes"));
        assertTrue(resultado.saida().contains("Diego Fernandes"));
    }

    @Test
    void comparaExamesEConveniosEntreCsvs() throws IOException {
        Path primeiro = tempDir.resolve("atendimentos1.csv");
        Path segundo = tempDir.resolve("atendimentos2.csv");
        Files.writeString(primeiro, """
                Paciente;Exame;Convenio;Data
                Ana Paula;HOLTER 24 HORAS;SUS;25/08/2026
                Bruno Carvalho;RADIOGRAFIA DE TORAX;SUS;25/08/2026
                """, StandardCharsets.UTF_8);
        Files.writeString(segundo, """
                Paciente;Exame;Convenio;Data
                Ana Paula;HOLTER 24 HORAS;SUS;25/08/2026
                Bruno Carvalho;RADIOGRAFIA DE COLUNA;SUS;03/09/2026
                """, StandardCharsets.UTF_8);
        Path relatorio = tempDir.resolve("atendimentos.html");

        Resultado resultado = executar(primeiro.toString(), segundo.toString(),
                "--relatorio", relatorio.toString(), "--mostrar-iguais");

        assertEquals(1, resultado.codigo());
        assertTrue(resultado.saida().contains("EXAMES/CONVÊNIOS DIFERENTES"));
        assertTrue(resultado.saida().contains("HOLTER 24 HORAS"));
        assertTrue(resultado.saida().contains("RADIOGRAFIA DE COLUNA"));
        assertTrue(resultado.saida().contains("SUS"));
        assertTrue(resultado.saida().contains("data: 25/08/2026"));
        assertTrue(resultado.saida().contains("data: 03/09/2026"));

        String html = ler(relatorio);
        assertTrue(html.contains("Nomes iguais e exames/convênios"));
        assertTrue(html.contains("Conferência de exames"));
        assertTrue(html.contains("RADIOGRAFIA DE COLUNA"));
        assertTrue(html.contains("<th>Data</th>"));
        assertTrue(html.contains("25/08/2026"));
        assertTrue(html.contains("03/09/2026"));
    }

    @Test
    void semArgumentosRetornaErroDeUso() {
        Resultado resultado = executar();
        assertEquals(2, resultado.codigo());
        assertTrue(resultado.erro().contains("Informe os dois arquivos"));
    }

    @Test
    void ajudaRetornaCodigoZero() {
        Resultado resultado = executar("--ajuda");
        assertEquals(0, resultado.codigo());
        assertTrue(resultado.saida().contains("COMPARADOR DE NOMES"));
    }

    private Resultado executar(String... argumentos) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        ByteArrayOutputStream erro = new ByteArrayOutputStream();
        int codigo;
        try (PrintStream saidaPs = new PrintStream(saida, true, StandardCharsets.UTF_8);
             PrintStream erroPs = new PrintStream(erro, true, StandardCharsets.UTF_8)) {
            codigo = new Aplicacao(saidaPs, erroPs).executar(argumentos);
        }
        return new Resultado(codigo,
                saida.toString(StandardCharsets.UTF_8),
                erro.toString(StandardCharsets.UTF_8));
    }

    private static String ler(Path arquivo) {
        try {
            return Files.readString(arquivo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void criarParComDiferencas(Path csv, Path xlsx) throws IOException {
        Files.writeString(csv, """
                Nome
                José da Silva
                Lucas Pereira
                Ana Paula
                Ana Paula
                Rafael Teixeira
                """, StandardCharsets.UTF_8);
        criarPlanilha(xlsx, "Jose da Silva", "Lucas Pereia", "Ana Paula", "Renata Cardoso");
    }

    private static void criarPlanilha(Path destino, String... nomes) throws IOException {
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            Sheet folha = livro.createSheet("Pessoas");
            Row cabecalho = folha.createRow(0);
            cabecalho.createCell(0).setCellValue("Nome");
            for (int i = 0; i < nomes.length; i++) {
                Row linha = folha.createRow(i + 1);
                linha.createCell(0).setCellValue(nomes[i]);
            }
            try (OutputStream saida = Files.newOutputStream(destino)) {
                livro.write(saida);
            }
        }
    }

    private static void criarPlanilhaMultiAbas(Path destino, String aba1, String[] nomes1,
                                               String aba2, String[] nomes2,
                                               String aba3, String[] nomes3) throws IOException {
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            criarFolha(livro, aba1, nomes1);
            criarFolha(livro, aba2, nomes2);
            criarFolha(livro, aba3, nomes3);
            try (OutputStream saida = Files.newOutputStream(destino)) {
                livro.write(saida);
            }
        }
    }

    private static void criarPlanilhaMultiAbas(Path destino, String aba1, String[] nomes1,
                                               String aba2, String[] nomes2) throws IOException {
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            criarFolha(livro, aba1, nomes1);
            criarFolha(livro, aba2, nomes2);
            try (OutputStream saida = Files.newOutputStream(destino)) {
                livro.write(saida);
            }
        }
    }

    private static void criarFolha(XSSFWorkbook livro, String nome, String[] nomes) {
        Sheet folha = livro.createSheet(nome);
        Row cabecalho = folha.createRow(0);
        cabecalho.createCell(0).setCellValue("Nome");
        for (int i = 0; i < nomes.length; i++) {
            Row linha = folha.createRow(i + 1);
            linha.createCell(0).setCellValue(nomes[i]);
        }
    }

    private record Resultado(int codigo, String saida, String erro) {
    }
}
