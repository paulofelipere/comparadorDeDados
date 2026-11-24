package org.example.servico;

import org.example.comparacao.ComparacaoMultipla;
import org.example.modelo.TipoArquivo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServicoComparacaoTest {

    @TempDir
    Path tempDir;

    @Test
    void juntaComparacoesDeVariosArquivosContraAReferencia() throws IOException {
        Path referencia = csv("referencia.csv", "Ana Paula", "Bruno Carvalho");
        Path segundo = csv("segundo.csv", "Ana Paula", "Carla Mendes");
        Path terceiro = csv("terceiro.csv", "Ana Paula", "Diego Fernandes");

        ComparacaoMultipla comparacao = ServicoComparacao.compararPares(
                List.of(parametros(referencia, segundo), parametros(referencia, terceiro)),
                List.of("1 x 2", "1 x 3"));

        assertEquals(2, comparacao.resultados().size());
        assertEquals(2, comparacao.comparacoesComDiferencas());
        assertTrue(comparacao.temDiferencas());
        assertTrue(comparacao.rotulo(0).startsWith("1 x 2"));
        assertTrue(comparacao.rotulo(1).startsWith("1 x 3"));
        assertTrue(comparacao.rotulo(0).contains("CSV x CSV"));

        assertEquals("Carla Mendes", comparacao.resultados().get(0).somente2().get(0).original());
        assertEquals("Diego Fernandes", comparacao.resultados().get(1).somente2().get(0).original());
    }

    private Path csv(String nome, String... nomes) throws IOException {
        Path arquivo = tempDir.resolve(nome);
        StringBuilder texto = new StringBuilder("nome\n");
        for (String nomePessoa : nomes) {
            texto.append(nomePessoa).append('\n');
        }
        Files.writeString(arquivo, texto.toString(), StandardCharsets.UTF_8);
        return arquivo;
    }

    private static ParametrosComparacao parametros(Path referencia, Path comparado) {
        return new ParametrosComparacao(
                referencia, TipoArquivo.CSV,
                comparado, TipoArquivo.CSV,
                null, null,
                null, null,
                null, null,
                false, false,
                false,
                0.88, true);
    }
}
