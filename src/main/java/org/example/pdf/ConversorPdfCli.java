package org.example.pdf;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Linha de comando do módulo de conversão PDF → XLSX.
 */
public final class ConversorPdfCli {

    private ConversorPdfCli() {
    }

    public static int executar(String[] argumentos, PrintStream saida, PrintStream erro) {
        if (argumentos.length < 1 || argumentos.length > 2) {
            erro.println("Uso: java -jar leituracsv.jar --converter-pdf <entrada.pdf> [saida.xlsx]");
            return 2;
        }

        try {
            Path entrada = Path.of(argumentos[0]);
            Path saidaXlsx = argumentos.length == 2
                    ? Path.of(argumentos[1])
                    : ConversorPdfXlsx.saidaPadrao(entrada);

            if (Files.exists(saidaXlsx)) {
                erro.println("O arquivo de saída já existe: " + saidaXlsx.toAbsolutePath()
                        + "\nEscolha outro nome de arquivo.");
                return 2;
            }

            ResultadoConversao resultado = ConversorPdfXlsx.converter(entrada, saidaXlsx);
            saida.println("PDF convertido com sucesso:");
            saida.println("  Entrada : " + resultado.arquivoPdf().toAbsolutePath());
            saida.println("  Saída   : " + resultado.arquivoXlsx().toAbsolutePath());
            saida.println("  Páginas : " + resultado.paginas());
            saida.println("  Abas    : " + resultado.abas());
            saida.println("  Linhas  : " + resultado.linhas());
            return 0;
        } catch (RuntimeException e) {
            erro.println("Erro: " + e.getMessage());
            return 2;
        }
    }
}
