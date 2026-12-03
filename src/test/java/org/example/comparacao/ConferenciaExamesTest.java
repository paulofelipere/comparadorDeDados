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

class ConferenciaExamesTest {

    @Test
    void confirmaExameQueConstaNosDoisArquivos() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals(1, linhas.size());
        ConferenciaExame linha = linhas.get(0);
        assertEquals("Ana Paula", linha.paciente());
        assertEquals("HEMOGRAMA COMPLETO", linha.exame());
        assertTrue(linha.feito());
        assertEquals("Sim", linha.feitoTexto());
        assertEquals("Confirmado nos dois arquivos", linha.motivo());
    }

    @Test
    void reconheceExamesComNomesSemelhantes() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETA", "SUS"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals(1, linhas.size());
        ConferenciaExame linha = linhas.get(0);
        assertTrue(linha.feito());
        assertTrue(linha.motivo().contains("HEMOGRAMA COMPLETA"));
        assertTrue(linha.motivo().contains("b.csv"));
        assertFalse(linha.motivo().contains("arquivo 2"));
        assertTrue(linha.motivo().contains("semelhança")
                || linha.motivo().contains("equivalente"));
    }

    @Test
    void informaQuandoOExameSoConstaEmUmArquivo() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS"},
                new String[]{"Bruno Carvalho", "RADIOGRAFIA DE TORAX", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS"},
                new String[]{"Bruno Carvalho", "ELETROCARDIOGRAMA", "SUS"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals(3, linhas.size());
        ConferenciaExame torax = procurar(linhas, "Bruno Carvalho", "RADIOGRAFIA DE TORAX").orElseThrow();
        assertFalse(torax.feito());
        assertEquals("Não", torax.feitoTexto());
        assertEquals("Não consta no arquivo b.csv", torax.motivo());

        ConferenciaExame eletro = procurar(linhas, "Bruno Carvalho", "ELETROCARDIOGRAMA").orElseThrow();
        assertFalse(eletro.feito());
        assertEquals("Não consta no arquivo a.csv", eletro.motivo());
    }

    @Test
    void informaExamesDePacienteQueSoExisteEmUmArquivo() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Carlos Pereira", "HEMOGRAMA COMPLETO", "SUS"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals(2, linhas.size());
        ConferenciaExame ana = procurar(linhas, "Ana Paula", "HEMOGRAMA COMPLETO").orElseThrow();
        assertFalse(ana.feito());
        assertEquals("Não consta no arquivo b.csv", ana.motivo());

        ConferenciaExame carlos = procurar(linhas, "Carlos Pereira", "HEMOGRAMA COMPLETO").orElseThrow();
        assertFalse(carlos.feito());
        assertEquals("Não consta no arquivo a.csv", carlos.motivo());
    }

    @Test
    void naoEquiparaExamesCurtosDiferentes() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "RX", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "RM", "SUS"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals(2, linhas.size());
        assertTrue(linhas.stream().noneMatch(ConferenciaExame::feito));
    }

    @Test
    void reconheceExamesComAbreviacoesDiferentes() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "USG DE ABDOMEN TOTAL", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "ULTRASSONOGRAFIA DE ABDOMEN TOTAL", "SUS"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals(1, linhas.size());
        assertTrue(linhas.get(0).feito());
        assertTrue(linhas.get(0).motivo().contains("ULTRASSONOGRAFIA"));
    }

    @Test
    void naoEquiparaModalidadesDiferentesNoMesmoPaciente() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "TC DE TORAX", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "RESSONANCIA DE TORAX", "SUS"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals(2, linhas.size());
        assertTrue(linhas.stream().noneMatch(ConferenciaExame::feito));
    }

    @Test
    void respeitaOLimiarConfiguradoParaExames() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "RADIOGRAFIA DE PE / DEDOS DO PE (DIREITO)", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "Pe DAP", "SUS"});

        assertTrue(conferir(primeiro, segundo, 0.75).stream().allMatch(ConferenciaExame::feito));
        assertTrue(conferir(primeiro, segundo, 0.85).stream().noneMatch(ConferenciaExame::feito));
    }

    @Test
    void informaAsDatasEncontradasParaOExame() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS", "25/08/2026"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS", "03/09/2026"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals(1, linhas.size());
        assertEquals("25/08/2026 / 03/09/2026", linhas.get(0).data());
        assertEquals("25/08/2026 / 03/09/2026", linhas.get(0).dataTexto());
    }

    @Test
    void informaDataDoExameQueSoConstaEmUmArquivo() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS", "25/08/2026"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Carlos Pereira", "HEMOGRAMA COMPLETO", "SUS", "03/09/2026"});

        List<ConferenciaExame> linhas = conferir(primeiro, segundo);

        assertEquals("25/08/2026", procurar(linhas, "Ana Paula", "HEMOGRAMA COMPLETO")
                .orElseThrow().data());
        assertEquals("03/09/2026", procurar(linhas, "Carlos Pereira", "HEMOGRAMA COMPLETO")
                .orElseThrow().data());
    }

    @Test
    void usaResultadoAnteriorComoNomeDaBaseCongelada() {
        FonteNomes base = fonte("resultado-anterior.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS"});
        FonteNomes novo = fonte("novo.csv",
                new String[]{"Ana Paula", "ELETROCARDIOGRAMA", "SUS"});

        List<ConferenciaExame> linhas = conferir(base, novo);

        assertTrue(linhas.stream().anyMatch(linha ->
                "Não consta no arquivo novo.csv".equals(linha.motivo())));
        assertTrue(linhas.stream().anyMatch(linha ->
                "Não consta no arquivo Resultado anterior".equals(linha.motivo())));
    }

    @Test
    void naoGeraConferenciaQuandoUmLadoNaoTemExames() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA COMPLETO", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "", "SUS"});

        assertTrue(ConferenciaExames.possuiExames(primeiro));
        assertFalse(ConferenciaExames.possuiExames(segundo));
        assertTrue(conferir(primeiro, segundo).isEmpty());
    }

    private static List<ConferenciaExame> conferir(FonteNomes primeiro, FonteNomes segundo) {
        return conferir(primeiro, segundo, ConferenciaExames.LIMIAR_EXAME);
    }

    private static List<ConferenciaExame> conferir(FonteNomes primeiro, FonteNomes segundo,
                                                   double limiar) {
        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(primeiro, segundo);
        return ConferenciaExames.gerar(resultado, limiar);
    }

    private static java.util.Optional<ConferenciaExame> procurar(List<ConferenciaExame> linhas,
                                                                 String paciente, String exame) {
        return linhas.stream()
                .filter(linha -> linha.paciente().equals(paciente) && linha.exame().equals(exame))
                .findFirst();
    }

    private static FonteNomes fonte(String arquivo, String[]... dados) {
        Path caminho = Path.of(arquivo);
        List<RegistroNome> registros = new ArrayList<>();
        int linha = 2;
        for (String[] dado : dados) {
            String data = dado.length > 3 ? dado[3] : "";
            registros.add(new RegistroNome(dado[0], NormalizadorNome.normalizar(dado[0]),
                    linha++, dado[1], dado[2], data));
        }
        return new FonteNomes(caminho, TipoArquivo.CSV, null, "", "coluna 1", registros);
    }
}
