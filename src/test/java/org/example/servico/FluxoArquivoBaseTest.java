package org.example.servico;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.example.comparacao.ComparacaoMultipla;
import org.example.comparacao.ConsolidadoNomes;
import org.example.comparacao.ResultadoComparacao;
import org.example.modelo.TipoArquivo;
import org.example.relatorio.ExportadorRelatorio;
import org.example.relatorio.SecaoRelatorio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Valida o fluxo do arquivo-base: duas comparações independentes com a base e
 * o consolidado das três origens.
 */
class FluxoArquivoBaseTest {

    @TempDir
    Path diretorio;

    @Test
    void comparaDoisArquivosComABaseEConsolidaAsTresOrigens() throws Exception {
        Path base = csv("TOTVS.csv", """
                Nome;Exame;Convenio;Data
                Ana Paula;HEMOGRAMA;SUS CONTRATO;01/10/2026
                Bruno Lima;RX TORAX;SUS;02/10/2026
                Carla Souza;MAMOGRAFIA;DX;03/10/2026
                """);
        Path primeiro = csv("SUS.csv", """
                Nome;Exame;Convenio;Data
                Ana Paula;HEMOGRAMA;SUS;04/10/2026
                Bruno Lima;RX COLUNA;SUS;05/10/2026
                Diego Alves;TC;UNIMED;06/10/2026
                """);
        Path segundo = csv("RADIUS.csv", """
                Nome;Exame;Convenio;Data
                Ana Paula;USG;SUS;07/10/2026
                Carla Souza;MAMOGRAFIA;DX;08/10/2026
                Eduarda Reis;RM;UNIMED;09/10/2026
                """);

        ResultadoComparacao comPrimeiro = comparar(base, primeiro);
        ResultadoComparacao comSegundo = comparar(base, segundo);

        assertEquals(2, comPrimeiro.quantidadeIguais());
        assertEquals(1, comPrimeiro.quantidadeDadosDiferentes());
        assertEquals(List.of("Carla Souza"), nomes(comPrimeiro.somente1()));
        assertEquals(List.of("Diego Alves"), nomes(comPrimeiro.somente2()));

        assertEquals(2, comSegundo.quantidadeIguais());
        assertEquals(1, comSegundo.quantidadeDadosDiferentes());
        assertEquals(List.of("Bruno Lima"), nomes(comSegundo.somente1()));
        assertEquals(List.of("Eduarda Reis"), nomes(comSegundo.somente2()));

        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(
                comPrimeiro.origem1(), comPrimeiro.origem2(), comSegundo.origem2());

        assertEquals(3, consolidado.origens());
        assertEquals(List.of("TOTVS", "SUS", "RADIUS"), consolidado.nomesOrigens());
        assertEquals(5, consolidado.linhas().size());

        ConsolidadoNomes.Linha ana = linha(consolidado, "Ana Paula");
        assertEquals(List.of("HEMOGRAMA", "USG"),
                ana.examesDetalhados().stream().map(ConsolidadoNomes.Exame::texto).toList());
        assertEquals(List.of(List.of(0, 1), List.of(2)),
                ana.examesDetalhados().stream().map(ConsolidadoNomes.Exame::origens).toList());
        assertEquals(List.of("SUS CONTRATO", "SUS", "SUS"), ana.conveniosPorOrigem());
        assertEquals(List.of("01/10/2026", "04/10/2026", "07/10/2026"), ana.datasPorOrigem());

        ConsolidadoNomes.Linha diego = linha(consolidado, "Diego Alves");
        assertEquals(List.of("", "UNIMED", ""), diego.conveniosPorOrigem());

        Path xlsx = diretorio.resolve("consolidado.xlsx");
        ExportadorRelatorio.exportar(new ComparacaoMultipla(
                        List.of(comPrimeiro, comSegundo), List.of(),
                        List.of("Base x SUS", "Base x RADIUS")),
                xlsx, 0.80, EnumSet.of(SecaoRelatorio.CONSOLIDADO), consolidado,
                Map.of(SecaoRelatorio.CONSOLIDADO, "Consolidado"));

        try (Workbook livro = WorkbookFactory.create(xlsx.toFile())) {
            assertEquals(1, livro.getNumberOfSheets());
            Sheet aba = livro.getSheet("Consolidado");
            assertNotNull(aba);
            Row cabecalho = aba.getRow(0);
            assertEquals("Nome", cabecalho.getCell(0).getStringCellValue());
            assertEquals("Exames", cabecalho.getCell(1).getStringCellValue());
            assertEquals("Convênio 1", cabecalho.getCell(2).getStringCellValue());
            assertEquals("Convênio 3", cabecalho.getCell(4).getStringCellValue());
            assertEquals("Data 1", cabecalho.getCell(5).getStringCellValue());
            assertEquals("Data 3", cabecalho.getCell(7).getStringCellValue());

            Set<String> pacientes = new HashSet<>();
            for (int linha = 1; linha <= aba.getLastRowNum(); linha++) {
                Row registro = aba.getRow(linha);
                if (registro == null || registro.getCell(0) == null) {
                    continue;
                }
                String nome = registro.getCell(0).getStringCellValue();
                if (nome.isBlank()) {
                    continue;
                }
                if (nome.startsWith("Legenda")) {
                    break;
                }
                pacientes.add(nome);
            }
            assertEquals(Set.of("Ana Paula", "Bruno Lima", "Carla Souza",
                    "Diego Alves", "Eduarda Reis"), pacientes);
        }
    }

    private static ResultadoComparacao comparar(Path base, Path arquivo) {
        return ServicoComparacao.comparar(new ParametrosComparacao(
                base, TipoArquivo.CSV, arquivo, TipoArquivo.CSV,
                null, null, null, null, ';', StandardCharsets.UTF_8,
                false, false, false, 0.88, true)).resultados().get(0);
    }

    private Path csv(String nome, String conteudo) throws Exception {
        Path arquivo = diretorio.resolve(nome);
        Files.writeString(arquivo, conteudo, StandardCharsets.UTF_8);
        return arquivo;
    }

    private static List<String> nomes(List<org.example.modelo.RegistroNome> registros) {
        return registros.stream().map(org.example.modelo.RegistroNome::original).toList();
    }

    private static ConsolidadoNomes.Linha linha(ConsolidadoNomes consolidado, String nome) {
        return consolidado.linhas().stream()
                .filter(linha -> linha.nome().equals(nome))
                .findFirst()
                .orElseThrow();
    }
}
