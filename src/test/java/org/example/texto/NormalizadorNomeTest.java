package org.example.texto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizadorNomeTest {

    @Test
    void removeAcentosEMaiusculas() {
        assertEquals("JOSE DA SILVA", NormalizadorNome.normalizar("José da Silva"));
        assertEquals("MARIA APARECIDA", NormalizadorNome.normalizar("MARIA APARECIDA"));
        assertEquals("JOAO", NormalizadorNome.normalizar("João"));
    }

    @Test
    void normalizaEspacosPontuacaoEAcentos() {
        assertEquals("ANA PAULA SOUZA", NormalizadorNome.normalizar("  Ana   Paula   Souza  "));
        assertEquals("D AVILA", NormalizadorNome.normalizar("D'Ávila"));
        assertEquals("ANA MARIA", NormalizadorNome.normalizar("Ana-Maria"));
        assertEquals("", NormalizadorNome.normalizar(null));
        assertEquals("", NormalizadorNome.normalizar("   "));
    }

    @Test
    void comparaGrafiaApenasRemovendoEspacosDasPontas() {
        assertTrue(NormalizadorNome.mesmaGrafia("José da Silva", " José da Silva "));
        assertFalse(NormalizadorNome.mesmaGrafia("José da Silva", "Jose da Silva"));
        assertFalse(NormalizadorNome.mesmaGrafia("ANA", "ana"));
    }
}
