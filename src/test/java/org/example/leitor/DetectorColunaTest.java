package org.example.leitor;

import org.example.excecao.LeituraException;
import org.example.modelo.FonteNomes;
import org.example.modelo.LinhaTabela;
import org.example.modelo.Tabela;
import org.example.modelo.TipoArquivo;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DetectorColunaTest {

    private static final Path ARQUIVO = Path.of("dados.csv");

    @Test
    void detectaColunaPeloCabecalho() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "id;nome;cidade",
                "1;Ana Paula;São Paulo",
                "2;Bruno Carvalho;Recife"), null, false, ARQUIVO, TipoArquivo.CSV);

        assertEquals(2, fonte.totalRegistros());
        assertEquals(TipoArquivo.CSV, fonte.tipo());
        assertEquals("\"nome\" (coluna 2)", fonte.coluna());
        assertEquals("Ana Paula", fonte.registros().get(0).original());
    }

    @Test
    void detectaColunaPeloConteudoQuandoNaoHaCabecalho() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Ana Paula;1",
                "Bruno Carvalho;2"), null, false, ARQUIVO, TipoArquivo.CSV);

        assertEquals(2, fonte.totalRegistros());
        assertEquals("coluna 1", fonte.coluna());
        assertEquals("Bruno Carvalho", fonte.registros().get(1).original());
    }

    @Test
    void prefereNomeDaPessoaEIgnoraNomeDaMae() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Nome da Mãe;Nome do Aluno",
                "Maria Souza;Ana Paula",
                "Joana Lima;Bruno Carvalho"), null, false, ARQUIVO, TipoArquivo.CSV);

        assertEquals("\"Nome do Aluno\" (coluna 2)", fonte.coluna());
        assertEquals("Ana Paula", fonte.registros().get(0).original());
    }

    @Test
    void detectaExameEConvenioPeloCabecalho() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Paciente;Exame;Convenio",
                "Ana Paula;HOLTER 24 HORAS;SUS",
                "Bruno Carvalho;RADIOGRAFIA DE TORAX;DX"), null, false, ARQUIVO,
                TipoArquivo.CSV);

        assertEquals(2, fonte.totalRegistros());
        assertEquals("HOLTER 24 HORAS", fonte.registros().get(0).exame());
        assertEquals("SUS", fonte.registros().get(0).convenio());
        assertEquals("RADIOGRAFIA DE TORAX", fonte.registros().get(1).exame());
        assertEquals("DX", fonte.registros().get(1).convenio());
    }

    @Test
    void preferePacienteEmVezDeNomeDoExame() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Paciente;Nome do exame;Convenio",
                "Ana Paula;HOLTER 24 HORAS;SUS",
                "Bruno Carvalho;RADIOGRAFIA;SUS"), null, false, ARQUIVO,
                TipoArquivo.CSV);

        assertEquals(2, fonte.totalRegistros());
        assertEquals("Ana Paula", fonte.registros().get(0).original());
        assertEquals("HOLTER 24 HORAS", fonte.registros().get(0).exame());
        assertEquals("SUS", fonte.registros().get(0).convenio());
    }

    @Test
    void reconheceAtividadeComoColunaDeExame() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Paciente;Atividade;Convenio;Data",
                "Ana Paula;ELETROCARDIOGRAMA;SUS;15/11/2026",
                "Bruno Carvalho;HOLTER 24 HORAS;DX;16/11/2026"), null, false, ARQUIVO,
                TipoArquivo.CSV);

        assertEquals(2, fonte.totalRegistros());
        assertEquals("Ana Paula", fonte.registros().get(0).original());
        assertEquals("ELETROCARDIOGRAMA", fonte.registros().get(0).exame());
        assertEquals("SUS", fonte.registros().get(0).convenio());
        assertEquals("HOLTER 24 HORAS", fonte.registros().get(1).exame());
    }

    @Test
    void prefereDataDeEntradaEDescartaDataDeNascimento() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Nome;Data Saída;Data Entrada;DATANASC",
                "Ana Paula;20/11/2026;15/11/2026;01/01/1990",
                "Bruno Carvalho;21/11/2026;16/11/2026;02/02/1985"), null, false, ARQUIVO,
                TipoArquivo.CSV);

        assertEquals("15/11/2026", fonte.registros().get(0).data());
        assertEquals("16/11/2026", fonte.registros().get(1).data());
    }

    @Test
    void detectaDataDoAtendimento() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Paciente;Exame;Convenio;Data",
                "Ana Paula;HOLTER;SUS;25/08/2026",
                "Bruno Carvalho;RX;DX;03/09/2026"), null, false, ARQUIVO, TipoArquivo.CSV);

        assertEquals("25/08/2026", fonte.registros().get(0).data());
        assertEquals("03/09/2026", fonte.registros().get(1).data());
    }

    @Test
    void ignoraDataDeNascimentoAoProcurarDataDoExame() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Nome;Data de Nascimento;Data do Exame",
                "Ana Paula;01/01/1990;25/08/2026",
                "Bruno Carvalho;02/02/1985;03/09/2026"), null, false, ARQUIVO,
                TipoArquivo.CSV);

        assertEquals("25/08/2026", fonte.registros().get(0).data());
        assertEquals("03/09/2026", fonte.registros().get(1).data());
    }

    @Test
    void aceitaColunaPorNome() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "matricula;Nome Completo",
                "1;Ana Paula",
                "2;Bruno Carvalho"), "nome completo", false, ARQUIVO, TipoArquivo.CSV);

        assertEquals(2, fonte.totalRegistros());
        assertEquals("\"Nome Completo\" (coluna 2)", fonte.coluna());
    }

    @Test
    void aceitaColunaPorIndice() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "id;nome",
                "1;Ana Paula",
                "2;Bruno Carvalho"), "2", false, ARQUIVO, TipoArquivo.CSV);

        assertEquals(2, fonte.totalRegistros());
        assertEquals("\"nome\" (coluna 2)", fonte.coluna());
    }

    @Test
    void erroQuandoColunaInformadaNaoExiste() {
        LeituraException erro = assertThrows(LeituraException.class,
                () -> DetectorColuna.detectar(tabela("id;nome", "1;Ana Paula"), "email", false, ARQUIVO, TipoArquivo.CSV));
        assertTrue(erro.getMessage().contains("não encontrada"));
        assertTrue(erro.getMessage().contains("nome"));
    }

    @Test
    void consideraCabecalhoComoDadoQuandoSolicitado() {
        FonteNomes fonte = DetectorColuna.detectar(tabela(
                "Ana Paula;1",
                "Bruno Carvalho;2"), null, true, ARQUIVO, TipoArquivo.CSV);

        assertEquals(2, fonte.totalRegistros());
    }

    private static Tabela tabela(String... linhas) {
        List<LinhaTabela> lista = new ArrayList<>();
        for (int i = 0; i < linhas.length; i++) {
            lista.add(new LinhaTabela(i + 1, new ArrayList<>(Arrays.asList(linhas[i].split(";", -1)))));
        }
        return new Tabela("", null, lista);
    }
}
