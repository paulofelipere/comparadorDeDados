package org.example.comparacao;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SituacaoNomeTest {

    @Test
    void descreveCadaMotivoDeDiferenca() {
        assertEquals("Idêntico", SituacaoNome.descrever(igual(
                "Ana Paula", "Ana Paula", List.of("HEMOGRAMA"), List.of("HEMOGRAMA"),
                List.of("SUS"), List.of("SUS"))));
        assertEquals("Grafia diferente", SituacaoNome.descrever(igual(
                "Ana Paula", "ANA PAULA", List.of("HEMOGRAMA"), List.of("HEMOGRAMA"),
                List.of("SUS"), List.of("SUS"))));
        assertEquals("Exames diferentes", SituacaoNome.descrever(igual(
                "Ana Paula", "Ana Paula", List.of("HEMOGRAMA"), List.of("RX TORAX"),
                List.of("SUS"), List.of("SUS"))));
        assertEquals("Convênios diferentes", SituacaoNome.descrever(igual(
                "Ana Paula", "Ana Paula", List.of("HEMOGRAMA"), List.of("HEMOGRAMA"),
                List.of("SUS"), List.of("DX"))));
        assertEquals("Exames e convênios diferentes", SituacaoNome.descrever(igual(
                "Ana Paula", "Ana Paula", List.of("HEMOGRAMA"), List.of("RX TORAX"),
                List.of("SUS"), List.of("DX"))));
        assertEquals("Grafia e exames diferentes", SituacaoNome.descrever(igual(
                "Ana Paula", "ANA PAULA", List.of("HEMOGRAMA"), List.of("RX TORAX"),
                List.of("SUS"), List.of("SUS"))));
        assertEquals("Grafia e convênios diferentes", SituacaoNome.descrever(igual(
                "Ana Paula", "ANA PAULA", List.of("HEMOGRAMA"), List.of("HEMOGRAMA"),
                List.of("SUS"), List.of("DX"))));
        assertEquals("Grafia, exames e convênios diferentes", SituacaoNome.descrever(igual(
                "Ana Paula", "ANA PAULA", List.of("HEMOGRAMA"), List.of("RX TORAX"),
                List.of("SUS"), List.of("DX"))));
    }

    @Test
    void consideraSusContratoComoSus() {
        NomeIgual igual = igual("Ana Paula", "Ana Paula",
                List.of("HEMOGRAMA"), List.of("HEMOGRAMA"),
                List.of("SUS"), List.of("SUS CONTRATO"));

        assertFalse(igual.conveniosDiferentes());
        assertEquals("Idêntico", SituacaoNome.descrever(igual, true, true));
    }

    @Test
    void ignoraCampoNaoComparavel() {
        NomeIgual apenasExames = igual(
                "Ana Paula", "Ana Paula", List.of("HEMOGRAMA"), List.of("RX TORAX"),
                List.of("SUS"), List.of("SUS"));

        assertEquals("Idêntico", SituacaoNome.descrever(apenasExames, false, true));
        assertEquals("Exames diferentes", SituacaoNome.descrever(apenasExames, true, false));
        assertEquals("Exames diferentes", SituacaoNome.descrever(apenasExames, true, true));
    }

    @Test
    void ignoraMaiusculasEPontuacaoNaComparacaoDosConjuntos() {
        assertEquals("Idêntico", SituacaoNome.descrever(igual(
                "Ana Paula", "Ana Paula",
                List.of("HEMOGRAMA COMPLETO", "RX DE TÓRAX"),
                List.of("hemograma completo", "RX DE TORAX"),
                List.of("SUS"), List.of("SUS"))));
        assertEquals("Idêntico", SituacaoNome.descrever(igual(
                "Ana Paula", "Ana Paula",
                List.of("HEMOGRAMA", "RX TORAX"),
                List.of("RX TORAX", "HEMOGRAMA"),
                List.of("SUS"), List.of("SUS"))));
    }

    private static NomeIgual igual(String nome1, String nome2,
                                   List<String> exames1, List<String> exames2,
                                   List<String> convenios1, List<String> convenios2) {
        return new NomeIgual("ana paula", nome1, 1, nome2, 2,
                exames1, convenios1, exames2, convenios2,
                List.of("01/10/2026"), List.of("01/10/2026"));
    }
}
