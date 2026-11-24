package org.example.modelo;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TipoArquivoTest {

    @Test
    void detectaPelaExtensao() {
        assertEquals(Optional.of(TipoArquivo.CSV), TipoArquivo.detectar(Path.of("pessoas.csv")));
        assertEquals(Optional.of(TipoArquivo.CSV), TipoArquivo.detectar(Path.of("PESSOAS.CSV")));
        assertEquals(Optional.of(TipoArquivo.XLSX), TipoArquivo.detectar(Path.of("pessoas.xlsx")));
        assertEquals(Optional.of(TipoArquivo.XLSX), TipoArquivo.detectar(Path.of("pessoas.xls")));
        assertTrue(TipoArquivo.detectar(Path.of("pessoas.txt")).isEmpty());
        assertTrue(TipoArquivo.detectar(Path.of("pessoas")).isEmpty());
    }

    @Test
    void converteNomeDoTipo() {
        assertEquals(TipoArquivo.CSV, TipoArquivo.porNome("csv"));
        assertEquals(TipoArquivo.CSV, TipoArquivo.porNome("CSV"));
        assertEquals(TipoArquivo.XLSX, TipoArquivo.porNome("xlsx"));
        assertEquals(TipoArquivo.XLSX, TipoArquivo.porNome("xls"));
        assertEquals(TipoArquivo.XLSX, TipoArquivo.porNome("excel"));
    }

    @Test
    void rejeitaTipoInvalido() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> TipoArquivo.porNome("pdf"));
        assertTrue(erro.getMessage().contains("csv ou xlsx"));
    }
}
