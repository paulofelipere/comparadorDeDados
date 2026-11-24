package org.example.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FiltroTabelaTest {

    @Test
    void ignoraAcentosEMaiusculas() {
        assertTrue(FiltroTabela.corresponde("RADIOGRAFIA DE TÓRAX", "torax"));
        assertTrue(FiltroTabela.corresponde("Sela Túrcica", "TURCICA"));
        assertTrue(FiltroTabela.corresponde("Ana Paula", "ana pau"));
    }

    @Test
    void procuraTrechoEmQualquerColuna() {
        List<String> linha = List.of("Ana Paula", "HEMOGRAMA COMPLETO", "SUS", "Sim");
        assertTrue(FiltroTabela.corresponde(linha, "sus"));
        assertTrue(FiltroTabela.corresponde(linha, "completo"));
        assertTrue(FiltroTabela.corresponde(linha, "sim"));
        assertFalse(FiltroTabela.corresponde(linha, "bruno"));
    }

    @Test
    void combinaVariosFiltrosComLogicaE() {
        List<String> linha = List.of("Ana Paula", "RADIOGRAFIA DE TORAX", "SUS", "Sim");

        assertTrue(FiltroTabela.corresponde(linha, List.of(
                new FiltroTabela.Criterio(-1, "ana"),
                new FiltroTabela.Criterio(-1, "torax"))));
        assertFalse(FiltroTabela.corresponde(linha, List.of(
                new FiltroTabela.Criterio(-1, "ana"),
                new FiltroTabela.Criterio(-1, "coluna"))));

        assertTrue(FiltroTabela.corresponde(linha, List.of(
                new FiltroTabela.Criterio(0, "paula"),
                new FiltroTabela.Criterio(2, "sus"))));
        assertFalse(FiltroTabela.corresponde(linha, List.of(
                new FiltroTabela.Criterio(0, "paula"),
                new FiltroTabela.Criterio(2, "dx"))));
        assertTrue(FiltroTabela.corresponde(linha, List.of(
                new FiltroTabela.Criterio(-1, "   "))));
    }

    @Test
    void filtroVazioOuNuloAceitaTudo() {
        assertTrue(FiltroTabela.corresponde("qualquer", null));
        assertTrue(FiltroTabela.corresponde("qualquer", ""));
        assertTrue(FiltroTabela.corresponde("qualquer", "   "));
        assertTrue(FiltroTabela.corresponde(List.of("a", "b"), ""));
    }

    @Test
    void valorNuloNaoQuebra() {
        assertTrue(FiltroTabela.corresponde((String) null, ""));
        assertFalse(FiltroTabela.corresponde((String) null, "x"));
    }
}
