package org.example.leitor;

import org.example.excecao.LeituraException;
import org.example.modelo.FonteNomes;
import org.example.modelo.Tabela;
import org.example.modelo.TipoArquivo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeitorCsvTest {

    @TempDir
    Path tempDir;

    @Test
    void leCsvComPontoEVirgulaEAspas() throws IOException {
        Path arquivo = tempDir.resolve("pessoas.csv");
        Files.writeString(arquivo, """
                id;nome;cidade
                1;"Silva, José";São Paulo
                2;Maria Aparecida;Recife
                """, StandardCharsets.UTF_8);

        Tabela tabela = LeitorCsv.ler(arquivo, null, null);
        assertEquals(3, tabela.linhas().size());
        assertEquals("Silva, José", tabela.linhas().get(1).valor(1));
        assertEquals(3, tabela.linhas().get(2).numero());

        FonteNomes fonte = DetectorColuna.detectar(tabela, null, false, arquivo, TipoArquivo.CSV);
        assertEquals(2, fonte.totalRegistros());
        assertEquals("Silva, José", fonte.registros().get(0).original());
        assertEquals(2, fonte.registros().get(0).linha());
    }

    @Test
    void detectaWindows1252QuandoUtf8Falha() throws IOException {
        Path arquivo = tempDir.resolve("latin1.csv");
        Files.write(arquivo, "id;nome\n1;José\n".getBytes(StandardCharsets.ISO_8859_1));

        Tabela tabela = LeitorCsv.ler(arquivo, null, null);
        assertEquals("José", tabela.linhas().get(1).valor(1));
    }

    @Test
    void removeBomDoPrimeiroCabecalho() throws IOException {
        Path arquivo = tempDir.resolve("bom.csv");
        Files.write(arquivo, ("\uFEFFnome;idade\nAna Paula;30\n").getBytes(StandardCharsets.UTF_8));

        Tabela tabela = LeitorCsv.ler(arquivo, null, null);
        assertEquals("nome", tabela.linhas().get(0).valor(0));
    }

    @Test
    void aceitaDelimitadorInformado() throws IOException {
        Path arquivo = tempDir.resolve("pipe.csv");
        Files.writeString(arquivo, "nome|idade\nAna|30\n", StandardCharsets.UTF_8);

        Tabela tabela = LeitorCsv.ler(arquivo, '|', null);
        assertEquals("Ana", tabela.linhas().get(1).valor(0));
    }

    @Test
    void erroQuandoArquivoNaoExiste() {
        LeituraException erro = assertThrows(LeituraException.class,
                () -> LeitorCsv.ler(tempDir.resolve("nao-existe.csv"), null, null));
        assertTrue(erro.getMessage().contains("não encontrado"));
    }
}
