package org.example.gui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JanelaComparadorLinkTest {

    @Test
    void aceitaHttpsDoDominioESubdominios() {
        assertTrue(JanelaComparador.linkSeguro(
                "https://github.com/paulofelipere", "github.com"));
        assertTrue(JanelaComparador.linkSeguro(
                "https://gist.github.com/paulofelipere", "github.com"));
        assertTrue(JanelaComparador.linkSeguro(
                "https://www.linkedin.com/in/paulofeliperezende/", "linkedin.com"));
        assertTrue(JanelaComparador.linkSeguro(
                "https://GITHUB.COM/paulofelipere", "github.com"));
    }

    @Test
    void recusaHttpOutroDominioEEnderecosInvalidos() {
        assertFalse(JanelaComparador.linkSeguro(
                "http://github.com/paulofelipere", "github.com"));
        assertFalse(JanelaComparador.linkSeguro(
                "https://github.com.evil.com/paulofelipere", "github.com"));
        assertFalse(JanelaComparador.linkSeguro(
                "https://github.com@evil.com/paulofelipere", "github.com"));
        assertFalse(JanelaComparador.linkSeguro(
                "https://linkedin.com/in/paulofeliperezende/", "github.com"));
        assertFalse(JanelaComparador.linkSeguro("", "github.com"));
        assertFalse(JanelaComparador.linkSeguro(null, "github.com"));
        assertFalse(JanelaComparador.linkSeguro("https://github.com/x", null));
        assertFalse(JanelaComparador.linkSeguro("https://github.com/x", " "));
        assertFalse(JanelaComparador.linkSeguro("nao é uma url", "github.com"));
    }
}
