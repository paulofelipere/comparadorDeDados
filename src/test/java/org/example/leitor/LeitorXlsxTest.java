package org.example.leitor;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.excecao.LeituraException;
import org.example.modelo.FonteNomes;
import org.example.modelo.Tabela;
import org.example.modelo.TipoArquivo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeitorXlsxTest {

    @TempDir
    Path tempDir;

    @Test
    void lePlanilhaEDetectaColunaDeNomes() throws IOException {
        Path arquivo = criarPlanilha(tempDir.resolve("pessoas.xlsx"));

        Tabela tabela = LeitorXlsx.ler(arquivo, null);
        assertEquals(3, tabela.linhas().size());
        assertEquals("aba \"Pessoas\"", tabela.local());

        FonteNomes fonte = DetectorColuna.detectar(tabela, null, false, arquivo, TipoArquivo.XLSX);
        assertEquals(2, fonte.totalRegistros());
        assertEquals(TipoArquivo.XLSX, fonte.tipo());
        assertEquals("Pessoas", fonte.aba());
        assertEquals("Ana Paula", fonte.registros().get(0).original());
        assertEquals(2, fonte.registros().get(0).linha());
        assertEquals("\"Nome Completo\" (coluna 2)", fonte.coluna());
    }

    @Test
    void leTodasAsAbasComDados() throws IOException {
        Path arquivo = tempDir.resolve("multi-abas.xlsx");
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            criarFolha(livro, "Clientes", "Ana Paula", "Bruno Carvalho");
            criarFolha(livro, "Fornecedores", "Carlos Lima", "Daniela Souza");
            livro.createSheet("Vazia");
            try (OutputStream saida = Files.newOutputStream(arquivo)) {
                livro.write(saida);
            }
        }

        List<Tabela> tabelas = LeitorXlsx.lerTodasAbas(arquivo);
        assertEquals(2, tabelas.size());
        assertEquals("Clientes", tabelas.get(0).nomeAba());
        assertEquals("Fornecedores", tabelas.get(1).nomeAba());
        assertEquals(List.of("Clientes", "Fornecedores", "Vazia"), LeitorXlsx.listarAbas(arquivo));
    }

    private static void criarFolha(XSSFWorkbook livro, String nome, String... nomes) {
        Sheet folha = livro.createSheet(nome);
        Row cabecalho = folha.createRow(0);
        cabecalho.createCell(0).setCellValue("Nome");
        for (int i = 0; i < nomes.length; i++) {
            Row linha = folha.createRow(i + 1);
            linha.createCell(0).setCellValue(nomes[i]);
        }
    }

    @Test
    void selecionaAbaPorNome() throws IOException {
        Path arquivo = criarPlanilhaComDuasAbas(tempDir.resolve("duas-abas.xlsx"));

        Tabela tabela = LeitorXlsx.ler(arquivo, "outra");
        assertEquals("aba \"Outra\"", tabela.local());
        assertEquals("Renata Cardoso", tabela.linhas().get(1).valor(0));
    }

    @Test
    void erroQuandoAbaNaoExiste() throws IOException {
        Path arquivo = criarPlanilha(tempDir.resolve("pessoas.xlsx"));

        LeituraException erro = assertThrows(LeituraException.class,
                () -> LeitorXlsx.ler(arquivo, "Inexistente"));
        assertTrue(erro.getMessage().contains("não encontrada"));
        assertTrue(erro.getMessage().contains("Pessoas"));
    }

    @Test
    void leCopiaTemporariaQuandoArquivoEstaEmUso() throws IOException {
        Path arquivo = tempDir.resolve("em-uso.xlsx");
        Files.writeString(arquivo, "conteudo-da-planilha", StandardCharsets.UTF_8);
        Path[] copia = new Path[1];

        String resultado = LeitorXlsx.lerComFallback(arquivo, caminho -> {
            if (caminho.equals(arquivo)) {
                throw new IOException("The process cannot access the file because it is "
                        + "being used by another process.");
            }
            copia[0] = caminho;
            assertTrue(caminho.getFileName().toString().endsWith(".xlsx"));
            return Files.readString(caminho, StandardCharsets.UTF_8);
        });

        assertEquals("conteudo-da-planilha", resultado);
        assertFalse(Files.exists(copia[0]));
    }

    @Test
    void tentaCopiaQuandoIOExceptionNaoTemMensagemConhecida() throws IOException {
        Path arquivo = tempDir.resolve("desconhecido.xlsx");
        Files.writeString(arquivo, "conteudo", StandardCharsets.UTF_8);

        String resultado = LeitorXlsx.lerComFallback(arquivo, caminho -> {
            if (caminho.equals(arquivo)) {
                throw new IOException("erro localizado sem palavra-chave");
            }
            return Files.readString(caminho, StandardCharsets.UTF_8);
        });

        assertEquals("conteudo", resultado);
    }

    @Test
    void propagaErroQueNaoSejaDeArquivoEmUso() throws IOException {
        Path arquivo = tempDir.resolve("invalido.xlsx");
        Files.writeString(arquivo, "x", StandardCharsets.UTF_8);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class, () ->
                LeitorXlsx.<String>lerComFallback(arquivo, caminho -> {
                    throw new IllegalArgumentException("formato inválido");
                }));
        assertTrue(erro.getMessage().contains("formato inválido"));
    }

    static Path criarPlanilha(Path destino) throws IOException {
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            Sheet folha = livro.createSheet("Pessoas");
            Row cabecalho = folha.createRow(0);
            cabecalho.createCell(0).setCellValue("ID");
            cabecalho.createCell(1).setCellValue("Nome Completo");
            cabecalho.createCell(2).setCellValue("Cargo");

            Row primeira = folha.createRow(1);
            primeira.createCell(0).setCellValue(1);
            primeira.createCell(1).setCellValue("Ana Paula");
            primeira.createCell(2).setCellValue("Analista");

            Row segunda = folha.createRow(2);
            segunda.createCell(0).setCellValue(2);
            segunda.createCell(1).setCellValue("Bruno Carvalho");
            segunda.createCell(2).setCellValue("Desenvolvedor");

            try (OutputStream saida = Files.newOutputStream(destino)) {
                livro.write(saida);
            }
        }
        return destino;
    }

    private static Path criarPlanilhaComDuasAbas(Path destino) throws IOException {
        try (XSSFWorkbook livro = new XSSFWorkbook()) {
            Sheet primeiraAba = livro.createSheet("Pessoas");
            Row linha = primeiraAba.createRow(0);
            linha.createCell(0).setCellValue("Ana Paula");

            Sheet outra = livro.createSheet("Outra");
            Row cabecalho = outra.createRow(0);
            cabecalho.createCell(0).setCellValue("Nome");
            Row dados = outra.createRow(1);
            dados.createCell(0).setCellValue("Renata Cardoso");

            try (OutputStream saida = Files.newOutputStream(destino)) {
                livro.write(saida);
            }
        }
        return destino;
    }
}
