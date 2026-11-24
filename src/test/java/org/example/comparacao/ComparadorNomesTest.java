package org.example.comparacao;

import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;
import org.example.modelo.TipoArquivo;
import org.example.texto.NormalizadorNome;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComparadorNomesTest {

    @Test
    void identificaTodasAsCategorias() {
        FonteNomes origem1 = fonte("pessoas.csv",
                "Ana Paula", "José da Silva", "Lucas Pereira", "Rafael Teixeira", "Ana Paula");
        FonteNomes origem2 = fonte("pessoas.xlsx",
                "Ana Paula", "Jose da Silva", "Lucas Pereia", "Renata Cardoso");

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(origem1, origem2);

        assertEquals(2, resultado.quantidadeIguais());
        assertEquals(1, resultado.quantidadeIguaisComGrafiaDiferente());
        assertEquals(1, resultado.quantidadeIguaisIdenticos());
        assertEquals(2, resultado.somente1().size());
        assertEquals(2, resultado.somente2().size());
        assertEquals(1, resultado.semelhantes().size());
        assertEquals(1, resultado.duplicados1().size());
        assertEquals(0, resultado.duplicados2().size());
        assertTrue(resultado.temDiferencas());

        ParSemelhante par = resultado.semelhantes().get(0);
        assertEquals("Lucas Pereira", par.nome1());
        assertEquals("Lucas Pereia", par.nome2());
        assertTrue(par.similaridade() > 0.9);

        Duplicado duplicado = resultado.duplicados1().get(0);
        assertEquals("Ana Paula", duplicado.nome());
        assertEquals(List.of(2, 6), duplicado.linhas());
    }

    @Test
    void arquivosComOsMesmosNomesNaoTemDiferencas() {
        FonteNomes origem1 = fonte("a.csv", "Ana Paula", "Bruno Carvalho");
        FonteNomes origem2 = fonte("b.csv", "Ana Paula", "Bruno Carvalho");

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(origem1, origem2);

        assertEquals(2, resultado.quantidadeIguais());
        assertFalse(resultado.temDiferencas());
    }

    @Test
    void diferencaDeAcentoContaComoGrafiaDiferente() {
        FonteNomes origem1 = fonte("a.csv", "José da Silva");
        FonteNomes origem2 = fonte("b.csv", "Jose da Silva");

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(origem1, origem2);

        assertEquals(1, resultado.quantidadeIguais());
        assertEquals(1, resultado.quantidadeIguaisComGrafiaDiferente());
        assertTrue(resultado.temDiferencas());
    }

    @Test
    void podeDesligarComparacaoPorSimilaridade() {
        FonteNomes origem1 = fonte("a.csv", "Lucas Pereira");
        FonteNomes origem2 = fonte("b.csv", "Lucas Pereia");

        ResultadoComparacao resultado = new ComparadorNomes(0.88, false).comparar(origem1, origem2);

        assertTrue(resultado.semelhantes().isEmpty());
        assertEquals(1, resultado.somente1().size());
        assertEquals(1, resultado.somente2().size());
        assertTrue(resultado.temDiferencas());
    }

    @Test
    void comparaExamesEConveniosDosNomesIguais() {
        FonteNomes origem1 = fonteComDados("a.csv",
                new String[]{"Ana Paula", "HOLTER 24 HORAS", "SUS"},
                new String[]{"Bruno Carvalho", "RADIOGRAFIA DE TORAX", "SUS"});
        FonteNomes origem2 = fonteComDados("b.csv",
                new String[]{"Ana Paula", "HOLTER 24 HORAS", "SUS"},
                new String[]{"Bruno Carvalho", "RADIOGRAFIA DE COLUNA", "SUS"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(origem1, origem2);

        assertEquals(2, resultado.quantidadeIguais());
        assertEquals(1, resultado.quantidadeDadosDiferentes());
        assertEquals(1, resultado.quantidadeIguaisIdenticos());
        assertTrue(resultado.temDiferencas());

        NomeIgual bruno = resultado.iguais().stream()
                .filter(igual -> igual.nome1().startsWith("Bruno"))
                .findFirst()
                .orElseThrow();
        assertTrue(bruno.dadosDiferentes());
        assertEquals(List.of("RADIOGRAFIA DE TORAX"), bruno.exames1());
        assertEquals(List.of("RADIOGRAFIA DE COLUNA"), bruno.exames2());
        assertEquals(List.of("SUS"), bruno.convenios1());
        assertEquals(List.of("SUS"), bruno.convenios2());
    }

    @Test
    void agrupaAsDatasDeCadaLado() {
        FonteNomes origem1 = fonteComDados("a.csv",
                new String[]{"Ana Paula", "HOLTER", "SUS", "25/08/2026"},
                new String[]{"Ana Paula", "RADIOGRAFIA", "SUS", "03/09/2026"});
        FonteNomes origem2 = fonteComDados("b.csv",
                new String[]{"Ana Paula", "HOLTER", "SUS", "25/08/2026"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(origem1, origem2);

        NomeIgual ana = resultado.iguais().get(0);
        assertEquals(List.of("25/08/2026", "03/09/2026"), ana.datas1());
        assertEquals(List.of("25/08/2026"), ana.datas2());
    }

    @Test
    void variosExamesDoMesmoPacienteNaoSaoDuplicados() {
        FonteNomes origem1 = fonteComDados("a.csv",
                new String[]{"Ana Paula", "HOLTER", "SUS"},
                new String[]{"Ana Paula", "RADIOGRAFIA", "SUS"});
        FonteNomes origem2 = fonteComDados("b.csv",
                new String[]{"Ana Paula", "HOLTER", "SUS"},
                new String[]{"Ana Paula", "RADIOGRAFIA", "SUS"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(origem1, origem2);

        assertEquals(1, resultado.quantidadeIguais());
        assertEquals(0, resultado.duplicados1().size());
        assertEquals(0, resultado.duplicados2().size());
        assertEquals(2, resultado.iguais().get(0).exames1().size());
        assertFalse(resultado.iguais().get(0).dadosDiferentes());
        assertFalse(resultado.temDiferencas());
    }

    @Test
    void naoTrataExamesAusentesEmUmDosLadosComoDiferenca() {
        FonteNomes origem1 = fonteComDados("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"});
        FonteNomes origem2 = fonteComDados("b.csv",
                new String[]{"Ana Paula", "", "SUS"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(origem1, origem2);

        assertFalse(resultado.examesComparaveis());
        assertTrue(resultado.conveniosComparaveis());
        assertEquals(0, resultado.quantidadeDadosDiferentes());
        assertEquals("Idêntico", SituacaoNome.descrever(resultado.iguais().get(0), resultado));
        assertFalse(resultado.temDiferencas());
    }

    @Test
    void comparaConveniosMesmoSemExamesNosDoisLados() {
        FonteNomes origem1 = fonteComDados("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"});
        FonteNomes origem2 = fonteComDados("b.csv",
                new String[]{"Ana Paula", "", "DX"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(origem1, origem2);

        assertFalse(resultado.examesComparaveis());
        assertTrue(resultado.conveniosComparaveis());
        assertEquals(1, resultado.quantidadeDadosDiferentes());
        assertEquals("Convênios diferentes",
                SituacaoNome.descrever(resultado.iguais().get(0), resultado));
    }

    private static FonteNomes fonte(String arquivo, String... nomes) {
        Path caminho = Path.of(arquivo);
        TipoArquivo tipo = TipoArquivo.detectar(caminho).orElse(TipoArquivo.CSV);
        List<RegistroNome> registros = new ArrayList<>();
        int linha = 2;
        for (String nome : nomes) {
            registros.add(new RegistroNome(nome, NormalizadorNome.normalizar(nome), linha++));
        }
        return new FonteNomes(caminho, tipo, null, "", "coluna 1", registros);
    }

    private static FonteNomes fonteComDados(String arquivo, String[]... dados) {
        Path caminho = Path.of(arquivo);
        TipoArquivo tipo = TipoArquivo.detectar(caminho).orElse(TipoArquivo.CSV);
        List<RegistroNome> registros = new ArrayList<>();
        int linha = 2;
        for (String[] dado : dados) {
            String data = dado.length > 3 ? dado[3] : "";
            registros.add(new RegistroNome(dado[0], NormalizadorNome.normalizar(dado[0]),
                    linha++, dado[1], dado[2], data));
        }
        return new FonteNomes(caminho, tipo, null, "", "coluna 1", registros);
    }
}
