package org.example.texto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimilaridadeTest {

    @Test
    void nomesIguaisTemSimilaridadeMaxima() {
        assertEquals(1.0, Similaridade.calcular("MARIA SILVA", "MARIA SILVA"), 0.0001);
    }

    @Test
    void detectaErroDeDigitacao() {
        double valor = Similaridade.calcular("LUCAS PEREIRA", "LUCAS PEREIA");
        assertTrue(valor > 0.95, "similaridade esperada > 0.95, obtida " + valor);
    }

    @Test
    void detectaSobrenomeAdicional() {
        double valor = Similaridade.calcular("PATRICIA GOMES", "PATRICIA GOMES DE OLIVEIRA");
        assertTrue(valor >= 0.85, "similaridade esperada >= 0.85, obtida " + valor);
    }

    @Test
    void nomesDiferentesTemSimilaridadeBaixa() {
        double valor = Similaridade.calcular("ANA PAULA", "CARLOS EDUARDO");
        assertTrue(valor < 0.7, "similaridade esperada < 0.7, obtida " + valor);
    }

    @Test
    void jaroWinklerEhSimetrico() {
        double ida = Similaridade.jaroWinkler("MARIA SILVA", "MARIA SILVIA");
        double volta = Similaridade.jaroWinkler("MARIA SILVIA", "MARIA SILVA");
        assertEquals(ida, volta, 0.0001);
        assertTrue(ida > 0.9);
    }

    @Test
    void levenshteinNormalizada() {
        assertEquals(1.0, Similaridade.levenshteinNormalizada("CASA", "CASA"), 0.0001);
        assertEquals(0.5, Similaridade.levenshteinNormalizada("CASA", "CELA"), 0.0001);
    }
}
