package org.example.comparacao;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatasTest {

    @Test
    void mostraDatasSemRepeticao() {
        assertEquals("25/08/2026; 03/09/2026",
                Datas.texto(List.of("25/08/2026", "25/08/2026", "03/09/2026")));
        assertEquals("", Datas.texto(List.of()));
    }

    @Test
    void comparaDatasDosDoisLados() {
        assertEquals("25/08/2026",
                Datas.comparacao(List.of("25/08/2026"), List.of("25/08/2026")));
        assertEquals("25/08/2026 / 03/09/2026",
                Datas.comparacao(List.of("25/08/2026"), List.of("03/09/2026")));
        assertEquals("25/08/2026",
                Datas.comparacao(List.of("25/08/2026"), List.of()));
        assertEquals("03/09/2026",
                Datas.comparacao(List.of(), List.of("03/09/2026")));
    }

    @Test
    void normalizaFormatosEquivalentes() {
        assertEquals("07/10/2026",
                Datas.comparacao(List.of("07/10/2026"), List.of("10/7/26")));
        assertEquals("07/10/2026",
                Datas.texto(List.of("07/10/2026", "10/7/26")));
        assertEquals("07/10/2026", Datas.ouTraco("10/7/26"));
        assertEquals("31/10/2026", Datas.ouTraco("10/31/26"));
    }

    @Test
    void usaTracoQuandoNaoHaData() {
        assertEquals("—", Datas.ouTraco(""));
        assertEquals("—", Datas.ouTraco((String) null));
        assertEquals("—", Datas.ouTraco(List.of()));
        assertEquals("25/08/2026", Datas.ouTraco("25/08/2026"));
        assertEquals("25/08/2026; 03/09/2026",
                Datas.ouTraco(List.of("25/08/2026", "03/09/2026")));
    }
}
