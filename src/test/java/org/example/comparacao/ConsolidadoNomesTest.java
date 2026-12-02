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

class ConsolidadoNomesTest {

    @Test
    void juntaExamesConveniosEDatasDasTresOrigens() {
        FonteNomes primeiro = fonte("rx-geral.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", "01/10/2026"});
        FonteNomes segundo = fonte("unit-rx.csv",
                new String[]{"Ana Paula", "RX TORAX", "DX", "02/10/2026"});
        FonteNomes terceiro = fonte("totvs.csv",
                new String[]{"ANA PAULA", "HEMOGRAMA", "SUS CONTRATO", "03/10/2026"});

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(
                primeiro, segundo, terceiro);

        assertEquals(1, consolidado.linhas().size());
        ConsolidadoNomes.Linha linha = consolidado.linhas().get(0);
        assertEquals("Ana Paula", linha.nome());
        assertEquals(List.of("HEMOGRAMA", "RX TORAX"), linha.exames());
        assertEquals(List.of("SUS", "DX", "SUS CONTRATO"), linha.conveniosPorOrigem());
        assertEquals(List.of("01/10/2026", "02/10/2026", "03/10/2026"),
                linha.datasPorOrigem());
        assertEquals(List.of("rx-geral", "unit-rx", "totvs"), consolidado.nomesOrigens());
        assertEquals(3, consolidado.origens());
    }

    @Test
    void agrupaPorNomeNormalizadoEIncluiQuemSoExisteEmUmaOrigem() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"José da Silva", "HEMOGRAMA", "SUS", ""},
                new String[]{"Ana Paula", "RX TORAX", "SUS", ""});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"JOSE DA SILVA", "HEMOGRAMA", "SUS", ""},
                new String[]{"Bruno Lima", "MAMOGRAFIA", "DX", ""});

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(primeiro, segundo);

        assertEquals(3, consolidado.linhas().size());
        assertEquals(List.of("Ana Paula", "Bruno Lima", "José da Silva"),
                consolidado.linhas().stream().map(ConsolidadoNomes.Linha::nome).toList());
        ConsolidadoNomes.Linha jose = consolidado.linhas().get(2);
        assertEquals(List.of("HEMOGRAMA"), jose.exames());
        assertEquals(List.of("SUS", "SUS"), jose.conveniosPorOrigem());
        assertEquals(List.of("", ""), jose.datasPorOrigem());
    }

    @Test
    void consideraErrosDeGrafiaAoAgruparPacientes() {
        FonteNomes primeiro = fonte("rx.csv",
                new String[]{"Lucas Pereira", "HEMOGRAMA", "SUS", "01/10/2026"});
        FonteNomes segundo = fonte("unit.csv",
                new String[]{"Lucas Pereia", "RX TORAX", "DX", "02/10/2026"});

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(primeiro, segundo);

        assertEquals(1, consolidado.linhas().size());
        ConsolidadoNomes.Linha linha = consolidado.linhas().get(0);
        assertEquals("Lucas Pereira", linha.nome());
        assertEquals(List.of("HEMOGRAMA", "RX TORAX"), linha.exames());
        assertEquals(List.of("SUS", "DX"), linha.conveniosPorOrigem());
    }

    @Test
    void naoJuntaNomesDiferentesSoPorCompartilharParteDoNome() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", ""});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula Santos", "RX TORAX", "DX", ""});

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(primeiro, segundo);

        assertEquals(2, consolidado.linhas().size());
    }

    @Test
    void normalizaDatasDosDoisFormatosEEliminaRepeticoes() {
        FonteNomes primeiro = fonte("rx.csv",
                new String[]{"Ana Paula", "RX TORAX", "SUS", "19/10/2026"});
        FonteNomes segundo = fonte("totvs.xlsx",
                new String[]{"Ana Paula", "RX GERAL", "SUS CONTRATO", "10/19/26"});
        FonteNomes terceiro = fonte("totvs2.xlsx",
                new String[]{"Ana Paula", "RX GERAL", "SUS", "10/2/26"});

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(
                primeiro, segundo, terceiro);

        assertEquals(List.of("19/10/2026", "19/10/2026", "02/10/2026"),
                consolidado.linhas().get(0).datasPorOrigem());
        assertEquals(3, consolidado.origens());
    }

    @Test
    void omiteColunaDeDataDeArquivoSemDatas() {
        FonteNomes semData = fonte("rx.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", ""});
        FonteNomes comData = fonte("unit.csv",
                new String[]{"Ana Paula", "RX TORAX", "DX", "02/10/2026"});
        FonteNomes comData2 = fonte("totvs.csv",
                new String[]{"Ana Paula", "RX TORAX", "SUS", "10/2/26"});

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(
                semData, comData, comData2);

        assertEquals(List.of(1, 2), consolidado.origensComData());
        assertEquals(List.of("", "02/10/2026", "02/10/2026"),
                consolidado.linhas().get(0).datasPorOrigem());
    }

    @Test
    void mantemUmaOrigemMesmoSemConvenioOuData() {
        FonteNomes fonte = fonte("nomes.csv", new String[]{"Ana Paula", "", "", ""});

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(fonte);

        assertEquals(1, consolidado.origens());
        assertTrue(consolidado.origensComData().isEmpty());
        assertTrue(consolidado.linhas().get(0).exames().isEmpty());
        assertEquals(List.of(""), consolidado.linhas().get(0).conveniosPorOrigem());
        assertEquals(List.of(""), consolidado.linhas().get(0).datasPorOrigem());
    }

    @Test
    void registraEmQuaisOrigensCadaExameAparece() {
        FonteNomes primeiro = fonte("rx-geral.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", "01/10/2026"});
        FonteNomes segundo = fonte("unit-rx.csv",
                new String[]{"Ana Paula", "RX TORAX", "DX", "02/10/2026"});
        FonteNomes terceiro = fonte("totvs.csv",
                new String[]{"ANA PAULA", "HEMOGRAMA", "SUS", "03/10/2026"});

        ConsolidadoNomes.Linha linha = ConsolidadoNomes.consolidar(
                primeiro, segundo, terceiro).linhas().get(0);
        List<ConsolidadoNomes.Exame> exames = linha.examesDetalhados();

        assertEquals(List.of("HEMOGRAMA", "RX TORAX"),
                exames.stream().map(ConsolidadoNomes.Exame::texto).toList());
        assertEquals(List.of(0, 2), exames.get(0).origens());
        assertEquals(List.of(1), exames.get(1).origens());
        assertTrue(exames.get(0).presenteEm(0));
        assertTrue(exames.get(0).presenteEm(2));
        assertFalse(exames.get(0).presenteEm(1));
        assertFalse(exames.get(1).presenteEm(0));
    }

    @Test
    void preservaOrigemDosExamesAoAgruparGrafiasSemelhantes() {
        FonteNomes primeiro = fonte("rx.csv",
                new String[]{"Lucas Pereira", "HEMOGRAMA", "SUS", ""});
        FonteNomes segundo = fonte("unit.csv",
                new String[]{"Lucas Pereia", "RX TORAX", "DX", ""});

        ConsolidadoNomes.Linha linha = ConsolidadoNomes.consolidar(
                primeiro, segundo).linhas().get(0);

        assertEquals(List.of(0), linha.examesDetalhados().get(0).origens());
        assertEquals(List.of(1), linha.examesDetalhados().get(1).origens());
    }

    @Test
    void incluiNomeDaAbaNaOrigemDoConsolidado() {
        FonteNomes fonte = new FonteNomes(Path.of("planilha.xlsx"), TipoArquivo.XLSX,
                "Turma A", "", "coluna 1",
                List.of(new RegistroNome("Ana Paula",
                        NormalizadorNome.normalizar("Ana Paula"), 2, "", "", "")));

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(fonte);

        assertEquals(List.of("planilha [Turma A]"), consolidado.nomesOrigens());
    }

    @Test
    void reconheceParticulasDuplicadasEErrosDeUmCaractere() {
        assertTrue(ConsolidadoNomes.mesmaPessoa(
                "janete reis de de oliveira", "janete reis de oliveira"));
        assertTrue(ConsolidadoNomes.mesmaPessoa(
                "brendo lima costa", "breno lima costa"));
        assertTrue(ConsolidadoNomes.mesmaPessoa(
                "iraci soaresdos santos", "iraci soares dos santos"));
        assertFalse(ConsolidadoNomes.mesmaPessoa(
                "marinita dos santos", "maria dos santos"));
        assertFalse(ConsolidadoNomes.mesmaPessoa(
                "edna ferreira dos santos", "edna vieira dos santos"));
    }

    private static FonteNomes fonte(String arquivo, String[]... dados) {
        Path caminho = Path.of(arquivo);
        List<RegistroNome> registros = new ArrayList<>();
        int linha = 2;
        for (String[] dado : dados) {
            registros.add(new RegistroNome(dado[0], NormalizadorNome.normalizar(dado[0]),
                    linha++, dado[1], dado[2], dado[3]));
        }
        return new FonteNomes(caminho, TipoArquivo.CSV, null, "", "coluna 1", registros);
    }
}
