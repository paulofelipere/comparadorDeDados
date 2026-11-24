package org.example;

import org.example.cli.Ajuda;
import org.example.cli.Configuracao;
import org.example.comparacao.ComparacaoMultipla;
import org.example.excecao.LeituraException;
import org.example.exemplos.GeradorExemplos;
import org.example.modelo.TipoArquivo;
import org.example.relatorio.ExportadorRelatorio;
import org.example.relatorio.RelatorioConsole;
import org.example.servico.ParametrosComparacao;
import org.example.servico.ServicoComparacao;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;

/**
 * Fluxo principal da aplicação: lê os dois arquivos, compara os nomes,
 * mostra o relatório e grava o arquivo de saída, se solicitado.
 */
public final class Aplicacao {

    private final PrintStream saida;
    private final PrintStream erro;

    public Aplicacao(PrintStream saida, PrintStream erro) {
        this.saida = saida;
        this.erro = erro;
    }

    /**
     * @return 0 sem diferenças, 1 com diferenças, 2 em caso de erro.
     */
    public int executar(String[] argumentos) {
        try {
            Configuracao configuracao = Configuracao.analisar(argumentos);

            if (configuracao.ajuda()) {
                saida.println(Ajuda.texto());
                return 0;
            }

            if (configuracao.gerarExemplos()) {
                List<Path> arquivos = GeradorExemplos.gerar(configuracao.diretorioExemplos());
                saida.println("Arquivos de exemplo criados:");
                saida.println("  CSV : " + arquivos.get(0).toAbsolutePath());
                saida.println("  XLSX: " + arquivos.get(1).toAbsolutePath());
                saida.println();
                saida.println("Para comparar, execute:");
                saida.println("  java -jar target/leituracsv.jar \""
                        + arquivos.get(0) + "\" \"" + arquivos.get(1) + "\"");
                return 0;
            }

            ComparacaoMultipla resultado = ServicoComparacao.comparar(new ParametrosComparacao(
                    configuracao.arquivo1(), resolverTipo(configuracao.arquivo1(), configuracao.tipo1(), 1),
                    configuracao.arquivo2(), resolverTipo(configuracao.arquivo2(), configuracao.tipo2(), 2),
                    configuracao.coluna1(), configuracao.coluna2(),
                    configuracao.aba1(), configuracao.aba2(),
                    configuracao.delimitador(), configuracao.codificacao(),
                    configuracao.semCabecalho1(), configuracao.semCabecalho2(),
                    configuracao.todasAbas(),
                    configuracao.limiar(), configuracao.usarSimilaridade()));

            RelatorioConsole.imprimir(resultado, saida, configuracao.mostrarIguais());

            if (configuracao.relatorio() != null) {
                ExportadorRelatorio.exportar(resultado, configuracao.relatorio());
                saida.println("Relatório salvo em: " + configuracao.relatorio().toAbsolutePath());
            }

            return resultado.temDiferencas() ? 1 : 0;
        } catch (IllegalArgumentException e) {
            erro.println("Erro: " + e.getMessage());
            erro.println();
            erro.println(Ajuda.texto());
            return 2;
        } catch (LeituraException e) {
            erro.println("Erro: " + e.getMessage());
            return 2;
        } catch (RuntimeException e) {
            erro.println("Erro inesperado: " + e.getClass().getSimpleName()
                    + (e.getMessage() == null ? "" : " - " + e.getMessage()));
            return 2;
        }
    }

    private static TipoArquivo resolverTipo(Path arquivo, TipoArquivo informado, int numero) {
        if (informado != null) {
            return informado;
        }
        return TipoArquivo.detectar(arquivo).orElseThrow(() -> new IllegalArgumentException(
                "Não foi possível identificar o tipo do arquivo " + numero + " ('"
                        + arquivo.getFileName() + "'). Use --tipo" + numero + " csv ou --tipo"
                        + numero + " xlsx."));
    }
}
