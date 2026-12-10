package org.example.util;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CriptografiaTemporariosTest {

    @Test
    void criptografaEDecifraConteudo() throws IOException {
        byte[] original = ("Nome;Exame;Convenio\n"
                + "Ana Paula;HEMOGRAMA;SUS\n").getBytes(StandardCharsets.UTF_8);

        byte[] cifrado = CriptografiaTemporarios.criptografar(original);

        assertFalse(Arrays.equals(original, cifrado));
        assertArrayEquals(original, CriptografiaTemporarios.decifrar(cifrado));
    }

    @Test
    void usaResultadosDiferentesParaOMesmoConteudo() {
        byte[] original = "conteudo sensivel".getBytes(StandardCharsets.UTF_8);

        byte[] primeiro = CriptografiaTemporarios.criptografar(original);
        byte[] segundo = CriptografiaTemporarios.criptografar(original);

        assertFalse(Arrays.equals(primeiro, segundo));
    }

    @Test
    void naoDeixaOTextoPuroNoArquivoCriptografado() {
        String texto = "PACIENTE CONFIDENCIAL";
        byte[] cifrado = CriptografiaTemporarios.criptografar(
                texto.getBytes(StandardCharsets.UTF_8));

        String comoTexto = new String(cifrado, StandardCharsets.ISO_8859_1);
        assertFalse(comoTexto.contains(texto));
    }

    @Test
    void rejeitaConteudoInvalido() {
        IOException erro = assertThrows(IOException.class, () ->
                CriptografiaTemporarios.decifrar("arquivo comum".getBytes(StandardCharsets.UTF_8)));

        assertTrue(erro.getMessage().contains("inválido"));
    }

    @Test
    void trataArquivoVazioComoInvalido() {
        assertThrows(IOException.class, () -> CriptografiaTemporarios.decifrar(new byte[0]));
    }
}
