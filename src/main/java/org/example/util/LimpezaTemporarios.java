package org.example.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Remove cópias temporárias deixadas por execuções anteriores interrompidas.
 *
 * <p>As cópias usadas para ler planilhas bloqueadas são apagadas logo após a leitura.
 * Se o programa for encerrado abruptamente durante essa janela, o arquivo pode
 * permanecer na pasta temporária do usuário. Esta limpeza roda na inicialização e
 * remove apenas arquivos de processos que já terminaram, evitando apagar arquivos
 * de outra instância em uso.</p>
 */
public final class LimpezaTemporarios {

    /** Prefixo usado em todos os arquivos temporários criados pelo programa. */
    public static final String PREFIXO = "leituracsv-";

    /**
     * Idade mínima para considerar abandonado um arquivo criado por versões antigas,
     * sem o PID no nome. As cópias normais existem por poucos milissegundos.
     */
    static final Duration IDADE_MINIMA = Duration.ofHours(1);

    /** Idade a partir da qual até um arquivo de processo vivo é considerado abandonado. */
    static final Duration IDADE_MAXIMA = Duration.ofDays(1);

    private LimpezaTemporarios() {
    }

    /**
     * Cria uma cópia temporária identificada pelo PID do processo atual, para que
     * uma execução futura saiba que ela ficou abandonada.
     */
    public static Path criarArquivoTemporario(String sufixo) throws IOException {
        long pid = ProcessHandle.current().pid();
        return Files.createTempFile(PREFIXO + pid + "-", sufixo);
    }

    /** Limpa os temporários antigos da pasta temporária padrão do sistema. */
    public static void limpar() {
        String temporario = System.getProperty("java.io.tmpdir");
        if (temporario == null || temporario.isBlank()) {
            return;
        }
        limpar(Path.of(temporario), IDADE_MINIMA);
    }

    /**
     * Remove arquivos com o prefixo do programa. Arquivos com PID de um processo já
     * encerrado são removidos na hora; arquivos de versões antigas, sem PID, usam o
     * limite de idade informado.
     *
     * @return quantidade de arquivos removidos
     */
    static int limpar(Path diretorio, Duration idadeMinima) {
        if (diretorio == null || idadeMinima == null || !Files.isDirectory(diretorio)) {
            return 0;
        }

        Instant limite = Instant.now().minus(idadeMinima);
        int removidos = 0;

        try (Stream<Path> arquivos = Files.list(diretorio)) {
            for (Path arquivo : (Iterable<Path>) arquivos::iterator) {
                if (!Files.isRegularFile(arquivo, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }
                String nome = arquivo.getFileName().toString();
                if (!nome.startsWith(PREFIXO)) {
                    continue;
                }
                try {
                    if (!podeRemover(arquivo, nome, limite)) {
                        continue;
                    }
                    if (Files.deleteIfExists(arquivo)) {
                        removidos++;
                    }
                } catch (IOException | SecurityException ignorado) {
                    // Arquivo em uso por outra instância ou sem permissão: mantém.
                }
            }
        } catch (IOException | RuntimeException ignorado) {
            // A limpeza é preventiva e nunca deve impedir a inicialização.
        }

        return removidos;
    }

    private static boolean podeRemover(Path arquivo, String nome, Instant limite) throws IOException {
        Long pid = pidDoNome(nome);
        Instant modificado = Files.getLastModifiedTime(
                arquivo, LinkOption.NOFOLLOW_LINKS).toInstant();

        if (pid == null) {
            // Formato antigo, sem PID: usa a idade mínima.
            return !modificado.isAfter(limite);
        }

        Optional<ProcessHandle> dono = ProcessHandle.of(pid);
        if (dono.isEmpty()) {
            return true;
        }
        // O processo ainda existe. Só remove se for antigo o bastante para indicar
        // que o PID foi reutilizado por outro programa.
        return modificado.isBefore(Instant.now().minus(IDADE_MAXIMA));
    }

    /** Extrai o PID de nomes como {@code leituracsv-12345-abc.xlsx}. */
    private static Long pidDoNome(String nome) {
        int inicio = PREFIXO.length();
        int fim = nome.indexOf('-', inicio);
        if (fim <= inicio) {
            return null;
        }
        try {
            return Long.parseLong(nome.substring(inicio, fim));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
