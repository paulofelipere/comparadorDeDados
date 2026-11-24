package org.example.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimpezaTemporariosTest {

    @TempDir
    Path diretorio;

    @Test
    void removeArquivosAntigosEDeProcessosEncerrados() throws IOException {
        Path antigo = Files.writeString(diretorio.resolve("leituracsv-antigo.xlsx"), "dados");
        Path recente = Files.writeString(diretorio.resolve("leituracsv-recente.xlsx"), "dados");
        Path outro = Files.writeString(diretorio.resolve("outro-antigo.xlsx"), "dados");
        Path pasta = Files.createDirectory(diretorio.resolve("leituracsv-pasta"));

        Path processoEncerrado = Files.writeString(
                diretorio.resolve("leituracsv-" + Long.MAX_VALUE + "-morto.xlsx"), "dados");
        Path processoAtual = Files.writeString(
                diretorio.resolve("leituracsv-" + ProcessHandle.current().pid() + "-vivo.xlsx"), "dados");
        Path processoAtualAntigo = Files.writeString(
                diretorio.resolve("leituracsv-" + ProcessHandle.current().pid() + "-antigo.xlsx"), "dados");

        Instant agora = Instant.now();
        Files.setLastModifiedTime(antigo, FileTime.from(agora.minus(Duration.ofHours(2))));
        Files.setLastModifiedTime(outro, FileTime.from(agora.minus(Duration.ofHours(2))));
        Files.setLastModifiedTime(pasta, FileTime.from(agora.minus(Duration.ofHours(2))));
        Files.setLastModifiedTime(processoAtualAntigo,
                FileTime.from(agora.minus(Duration.ofDays(2))));

        int removidos = LimpezaTemporarios.limpar(diretorio, Duration.ofHours(1));

        assertEquals(3, removidos);
        assertFalse(Files.exists(antigo));
        assertFalse(Files.exists(processoEncerrado));
        assertFalse(Files.exists(processoAtualAntigo));
        assertTrue(Files.exists(recente));
        assertTrue(Files.exists(processoAtual));
        assertTrue(Files.exists(outro));
        assertTrue(Files.isDirectory(pasta));
    }

    @Test
    void criaTemporarioComOPidDoProcessoAtual() throws IOException {
        Path criado = LimpezaTemporarios.criarArquivoTemporario(".xlsx");
        try {
            String nome = criado.getFileName().toString();
            assertTrue(nome.startsWith(
                    LimpezaTemporarios.PREFIXO + ProcessHandle.current().pid() + "-"));
            assertTrue(nome.endsWith(".xlsx"));
        } finally {
            Files.deleteIfExists(criado);
        }
    }

    @Test
    void ignoraDiretorioInexistente() {
        Path inexistente = diretorio.resolve("nao-existe");
        assertEquals(0, LimpezaTemporarios.limpar(inexistente, Duration.ofHours(1)));
    }
}
