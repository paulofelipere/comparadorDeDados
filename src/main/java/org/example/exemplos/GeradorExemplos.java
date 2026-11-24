package org.example.exemplos;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.excecao.LeituraException;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Cria um par de arquivos de exemplo (CSV e XLSX) com diferenças conhecidas,
 * útil para testar o programa rapidamente.
 */
public final class GeradorExemplos {

    private static final String[][] PESSOAS = {
            // nome no CSV, nome na planilha
            {"Ana Paula Souza", "Ana Paula Souza"},
            {"Bruno Carvalho", "Bruno Carvalho"},
            {"Carla Mendes", "Carla Mendes"},
            {"Diego Fernandes", "Diego Fernandes"},
            {"Eduardo Ramos", "Eduardo Ramos"},
            {"Fernanda Lima", "Fernanda Lima"},
            {"Gabriel Martins", "Gabriel Martins"},
            {"Helena Costa", "Helena Costa"},
            {"Igor Nunes", "Igor Nunes"},
            {"Juliana Alves", "Juliana Alves"},
            {"José da Silva", "Jose da Silva"},
            {"Maria Aparecida dos Santos", "Maria  Aparecida dos Santos"},
            {"Lucas Pereira", "Lucas Pereia"},
            {"Patrícia Gomes", "Patricia Gomes de Oliveira"},
    };

    private static final String[] SOMENTE_ARQUIVO_1 = {
            "Rafael Teixeira", "Sofia Barbosa", "Thiago Moreira"
    };

    private static final String[] SOMENTE_ARQUIVO_2 = {
            "Renata Cardoso", "Vitor Hugo Azevedo", "Larissa Pinto"
    };

    private GeradorExemplos() {
    }

    /** @return os arquivos criados, primeiro o CSV e depois o XLSX. */
    public static List<Path> gerar(Path diretorio) {
        try {
            Files.createDirectories(diretorio);
            Path csv = diretorio.resolve("pessoas.csv");
            Path xlsx = diretorio.resolve("pessoas.xlsx");
            escreverCsv(csv);
            escreverXlsx(xlsx);
            return List.of(csv, xlsx);
        } catch (IOException e) {
            throw new LeituraException("Não foi possível criar os arquivos de exemplo em '"
                    + diretorio.toAbsolutePath() + "': " + e.getMessage(), e);
        }
    }

    private static void escreverCsv(Path destino) throws IOException {
        try (Writer escritor = new OutputStreamWriter(Files.newOutputStream(destino), StandardCharsets.UTF_8)) {
            escritor.write('\uFEFF');
            try (CSVPrinter impressora = new CSVPrinter(escritor, CSVFormat.DEFAULT.builder()
                    .setDelimiter(';')
                    .setHeader("id", "nome", "departamento")
                    .build())) {

                int id = 1;
                for (String[] pessoa : PESSOAS) {
                    impressora.printRecord(id++, pessoa[0], departamento(id));
                }
                // Duplicata proposital (grafia em minúsculas).
                impressora.printRecord(id++, "ana paula souza", "Financeiro");
                for (String nome : SOMENTE_ARQUIVO_1) {
                    impressora.printRecord(id++, nome, departamento(id));
                }
            }
        }
    }

    private static void escreverXlsx(Path destino) throws IOException {
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            Sheet folha = livro.createSheet("Pessoas");

            Row cabecalho = folha.createRow(0);
            cabecalho.createCell(0).setCellValue("Matrícula");
            cabecalho.createCell(1).setCellValue("Nome Completo");
            cabecalho.createCell(2).setCellValue("Cargo");

            int linha = 1;
            int matricula = 1001;
            for (String[] pessoa : PESSOAS) {
                Row registro = folha.createRow(linha++);
                Cell celulaMatricula = registro.createCell(0);
                celulaMatricula.setCellValue(matricula++);
                registro.createCell(1).setCellValue(pessoa[1]);
                registro.createCell(2).setCellValue(cargo(linha));
            }
            for (String nome : SOMENTE_ARQUIVO_2) {
                Row registro = folha.createRow(linha++);
                registro.createCell(0).setCellValue(matricula++);
                registro.createCell(1).setCellValue(nome);
                registro.createCell(2).setCellValue(cargo(linha));
            }

            folha.setColumnWidth(0, 12 * 256);
            folha.setColumnWidth(1, 32 * 256);
            folha.setColumnWidth(2, 20 * 256);

            try (OutputStream saida = Files.newOutputStream(destino)) {
                livro.write(saida);
            }
        }
    }

    private static String departamento(int indice) {
        String[] departamentos = {"Financeiro", "TI", "RH", "Comercial", "Logística", "Marketing"};
        return departamentos[Math.floorMod(indice, departamentos.length)];
    }

    private static String cargo(int indice) {
        String[] cargos = {"Analista", "Assistente", "Coordenador", "Gerente", "Estagiário"};
        return cargos[Math.floorMod(indice, cargos.length)];
    }
}
