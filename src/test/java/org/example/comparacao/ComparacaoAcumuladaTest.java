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

class ComparacaoAcumuladaTest {

    @Test
    void consolidaUniaoDosArquivosSemDuplicar() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", "25/08/2026"},
                new String[]{"Bruno Carvalho", "RADIOGRAFIA DE TORAX", "SUS", "25/08/2026"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", "25/08/2026"},
                new String[]{"Carla Mendes", "TOMOGRAFIA", "DX", "26/08/2026"});

        ComparacaoMultipla comparacao = comparar(primeiro, segundo);
        FonteNomes base = ComparacaoAcumulada.consolidar(comparacao);

        assertEquals(3, base.totalRegistros());
        assertEquals(List.of("Ana Paula", "Bruno Carvalho", "Carla Mendes"),
                base.registros().stream().map(RegistroNome::original).toList());
        assertEquals("resultado congelado", base.coluna());
    }

    @Test
    void preservaExamesComDescricoesDiferentesNaUniao() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "RX DE TORAX", "SUS", "25/08/2026"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "RADIOGRAFIA DE TORAX", "SUS", "25/08/2026"});

        FonteNomes base = ComparacaoAcumulada.consolidar(comparar(primeiro, segundo));

        assertEquals(2, base.totalRegistros());
    }

    @Test
    void comparaNovoArquivoComABaseConsolidada() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", "25/08/2026"},
                new String[]{"Bruno Carvalho", "RADIOGRAFIA DE TORAX", "SUS", "25/08/2026"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", "25/08/2026"},
                new String[]{"Bruno Carvalho", "RADIOGRAFIA DE TORAX", "SUS", "25/08/2026"});
        FonteNomes base = ComparacaoAcumulada.consolidar(comparar(primeiro, segundo));

        FonteNomes novo = fonte("c.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS", "30/09/2026"},
                new String[]{"Carla Mendes", "TOMOGRAFIA", "DX", "30/09/2026"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true).comparar(base, novo);

        assertEquals(1, resultado.iguais().size());
        assertEquals("Ana Paula", resultado.iguais().get(0).nome1());
        assertEquals(1, resultado.somente1().size());
        assertEquals("Bruno Carvalho", resultado.somente1().get(0).original());
        assertEquals(1, resultado.somente2().size());
        assertEquals("Carla Mendes", resultado.somente2().get(0).original());
    }

    private static ComparacaoMultipla comparar(FonteNomes primeiro, FonteNomes segundo) {
        ResultadoComparacao resultado = new ComparadorNomes(0.88, true)
                .comparar(primeiro, segundo);
        return new ComparacaoMultipla(List.of(resultado), List.of());
    }

    private static FonteNomes fonte(String arquivo, String[]... dados) {
        Path caminho = Path.of(arquivo);
        List<RegistroNome> registros = new ArrayList<>();
        int linha = 1;
        for (String[] dado : dados) {
            registros.add(new RegistroNome(dado[0], NormalizadorNome.normalizar(dado[0]),
                    linha++, dado[1], dado[2], dado.length > 3 ? dado[3] : ""));
        }
        return new FonteNomes(caminho, TipoArquivo.detectar(caminho).orElse(TipoArquivo.CSV),
                null, "", "coluna 1", registros);
    }
}
