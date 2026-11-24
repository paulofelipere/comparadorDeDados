package org.example.relatorio;

import org.example.comparacao.ComparacaoMultipla;
import org.example.comparacao.Datas;
import org.example.comparacao.Duplicado;
import org.example.comparacao.NomeIgual;
import org.example.comparacao.ParSemelhante;
import org.example.comparacao.ResultadoComparacao;
import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;

import java.io.PrintStream;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Exibe o resultado da comparação no terminal.
 */
public final class RelatorioConsole {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final int LARGURA_RESUMO = 58;
    private static final String SEPARADOR = "-".repeat(64);
    private static final String BARRA = "=".repeat(64);

    private RelatorioConsole() {
    }

    public static void imprimir(ResultadoComparacao resultado, PrintStream saida) {
        imprimir(resultado, saida, false);
    }

    public static void imprimir(ResultadoComparacao resultado, PrintStream saida, boolean mostrarIguais) {
        saida.println(BARRA);
        saida.println(" COMPARAÇÃO DE NOMES");
        saida.println(BARRA);
        saida.println();
        imprimirCorpo(resultado, saida, mostrarIguais);
    }

    public static void imprimir(ComparacaoMultipla comparacao, PrintStream saida, boolean mostrarIguais) {
        if (comparacao.unica()) {
            imprimir(comparacao.resultados().get(0), saida, mostrarIguais);
            imprimirAvisos(comparacao.avisos(), saida);
            return;
        }

        int quantidade = comparacao.resultados().size();
        saida.println(BARRA);
        saida.println(" COMPARAÇÃO DE NOMES");
        saida.println(BARRA);
        saida.println(" Comparações: " + quantidade);
        saida.println(" Com diferenças: " + comparacao.comparacoesComDiferencas());
        saida.println();
        imprimirAvisos(comparacao.avisos(), saida);

        for (int i = 0; i < quantidade; i++) {
            ResultadoComparacao resultado = comparacao.resultados().get(i);
            saida.println(SEPARADOR);
            saida.println(" COMPARAÇÃO " + (i + 1) + "/" + quantidade + ": " + comparacao.rotulo(i)
                    + (resultado.temDiferencas() ? "  [DIFERENÇAS]" : "  [SEM DIFERENÇAS]"));
            saida.println(SEPARADOR);
            saida.println();
            imprimirCorpo(resultado, saida, mostrarIguais);
            saida.println();
        }

        saida.println(BARRA);
        if (comparacao.temDiferencas()) {
            saida.println(" RESULTADO GERAL: " + comparacao.comparacoesComDiferencas() + " DE " + quantidade
                    + " COMPARAÇÃO(ÕES) COM DIFERENÇAS");
        } else {
            saida.println(" RESULTADO GERAL: NENHUMA DIFERENÇA ENCONTRADA NAS COMPARAÇÕES");
        }
        saida.println(BARRA);
    }

    private static void imprimirAvisos(List<String> avisos, PrintStream saida) {
        if (avisos.isEmpty()) {
            return;
        }
        saida.println(SEPARADOR);
        saida.println(" AVISOS");
        saida.println(SEPARADOR);
        for (String aviso : avisos) {
            saida.println("  - " + aviso);
        }
        saida.println();
    }

    private static void imprimirCorpo(ResultadoComparacao resultado, PrintStream saida,
                                      boolean mostrarIguais) {
        imprimirFonte("Arquivo 1", resultado.origem1(), saida);
        imprimirFonte("Arquivo 2", resultado.origem2(), saida);
        saida.println();

        saida.println("RESUMO");
        saida.println(SEPARADOR);
        item(saida, "Nomes iguais (idênticos)", resultado.quantidadeIguaisIdenticos());
        item(saida, "Iguais com grafia diferente", resultado.quantidadeIguaisComGrafiaDiferente());
        item(saida, "Iguais com exames/convênios diferentes", resultado.quantidadeDadosDiferentes());
        item(saida, "Somente no arquivo 1", resultado.somente1().size());
        item(saida, "Somente no arquivo 2", resultado.somente2().size());
        item(saida, "Semelhantes (possível mesmo nome)", resultado.semelhantes().size());
        item(saida, "Duplicados no arquivo 1", resultado.duplicados1().size());
        item(saida, "Duplicados no arquivo 2", resultado.duplicados2().size());
        saida.println(SEPARADOR);
        if (resultado.temDiferencas()) {
            saida.println(" RESULTADO: FORAM ENCONTRADAS DIFERENÇAS");
        } else {
            saida.println(" RESULTADO: NENHUMA DIFERENÇA ENCONTRADA");
        }
        saida.println(BARRA);
        saida.println();

        imprimirIguaisComGrafiaDiferente(resultado, saida);
        imprimirDadosDiferentes(resultado.iguais(), saida);
        imprimirSomente("SOMENTE NO ARQUIVO 1", resultado.origem1(), resultado.somente1(), saida);
        imprimirSomente("SOMENTE NO ARQUIVO 2", resultado.origem2(), resultado.somente2(), saida);
        imprimirSemelhantes(resultado.semelhantes(), saida);
        imprimirDuplicados("DUPLICADOS NO ARQUIVO 1", resultado.origem1(), resultado.duplicados1(), saida);
        imprimirDuplicados("DUPLICADOS NO ARQUIVO 2", resultado.origem2(), resultado.duplicados2(), saida);
        if (mostrarIguais) {
            imprimirIguais(resultado.iguais(), saida);
        }
    }

    private static void imprimirFonte(String rotulo, FonteNomes fonte, PrintStream saida) {
        String nome = nomeFonte(fonte);
        String local = nome.startsWith("Resultado anterior")
                ? nome
                : fonte.arquivo().toAbsolutePath().toString();
        saida.println(rotulo + " (" + fonte.tipo().rotulo() + ") : " + local);
        if (fonte.local() != null && !fonte.local().isBlank()) {
            saida.println("       " + fonte.local());
        }
        saida.println("       Coluna: " + fonte.coluna()
                + " | " + fonte.totalRegistros() + " registro(s)"
                + " | " + fonte.totalNomesDistintos() + " nome(s) distinto(s)");
    }

    private static void item(PrintStream saida, String rotulo, int valor) {
        String inicio = "  " + rotulo + " ";
        int pontos = Math.max(3, LARGURA_RESUMO - inicio.length());
        saida.printf("%s%s %d%n", inicio, ".".repeat(pontos), valor);
    }

    private static void imprimirIguaisComGrafiaDiferente(ResultadoComparacao resultado, PrintStream saida) {
        List<NomeIgual> diferentes = resultado.iguais().stream()
                .filter(NomeIgual::grafiaDiferente)
                .toList();
        if (diferentes.isEmpty()) {
            return;
        }
        cabecalho("IGUAIS COM GRAFIA DIFERENTE", diferentes.size(), saida);
        for (NomeIgual igual : diferentes) {
            saida.println("  Arquivo 1, linha " + igual.linha1() + ": " + igual.nome1());
            saida.println("  Arquivo 2, linha " + igual.linha2() + ": " + igual.nome2());
            saida.println("  (comparados como: " + igual.normalizado() + ")");
            String datas = Datas.comparacao(igual.datas1(), igual.datas2());
            if (!datas.isEmpty()) {
                saida.println("  data: " + datas);
            }
            saida.println();
        }
    }

    private static void imprimirSomente(String titulo, FonteNomes fonte,
                                        List<RegistroNome> registros, PrintStream saida) {
        if (registros.isEmpty()) {
            return;
        }
        cabecalho(titulo + " — " + nomeFonte(fonte), registros.size(), saida);
        for (RegistroNome registro : registros) {
            saida.println("  linha " + registro.linha() + ": " + registro.original()
                    + dados(registro.exame(), registro.convenio(), registro.data()));
        }
        saida.println();
    }

    private static void imprimirSemelhantes(List<ParSemelhante> pares, PrintStream saida) {
        if (pares.isEmpty()) {
            return;
        }
        cabecalho("NOMES SEMELHANTES (POSSÍVEL MESMO NOME)", pares.size(), saida);
        for (ParSemelhante par : pares) {
            saida.println("  Arquivo 1, linha " + par.linha1() + ": " + par.nome1());
            saida.println("    " + dados(par.exames1(), par.convenios1(), par.datas1()));
            saida.println("  Arquivo 2, linha " + par.linha2() + ": " + par.nome2());
            saida.println("    " + dados(par.exames2(), par.convenios2(), par.datas2()));
            saida.println("  similaridade: " + formatarPercentual(par.similaridade()));
            saida.println();
        }
    }

    private static void imprimirDadosDiferentes(List<NomeIgual> iguais, PrintStream saida) {
        List<NomeIgual> diferentes = iguais.stream()
                .filter(NomeIgual::dadosDiferentes)
                .toList();
        if (diferentes.isEmpty()) {
            return;
        }
        cabecalho("EXAMES/CONVÊNIOS DIFERENTES", diferentes.size(), saida);
        for (NomeIgual igual : diferentes) {
            saida.println("  Arquivo 1, linha " + igual.linha1() + ": " + igual.nome1());
            saida.println("    " + dados(igual.exames1(), igual.convenios1(), igual.datas1()));
            saida.println("  Arquivo 2, linha " + igual.linha2() + ": " + igual.nome2());
            saida.println("    " + dados(igual.exames2(), igual.convenios2(), igual.datas2()));
            saida.println();
        }
    }

    private static void imprimirDuplicados(String titulo, FonteNomes fonte,
                                           List<Duplicado> duplicados, PrintStream saida) {
        if (duplicados.isEmpty()) {
            return;
        }
        cabecalho(titulo + " — " + nomeFonte(fonte), duplicados.size(), saida);
        for (Duplicado duplicado : duplicados) {
            String linhas = duplicado.linhas().stream()
                    .map(String::valueOf)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            saida.println("  " + duplicado.nome()
                    + dados(duplicado.exame(), duplicado.convenio(), Datas.texto(duplicado.datas()))
                    + " (linhas " + linhas + ")");
        }
        saida.println();
    }

    private static void imprimirIguais(List<NomeIgual> iguais, PrintStream saida) {
        if (iguais.isEmpty()) {
            return;
        }
        cabecalho("NOMES IGUAIS", iguais.size(), saida);
        for (NomeIgual igual : iguais) {
            saida.println("  Arquivo 1, linha " + igual.linha1()
                    + " / Arquivo 2, linha " + igual.linha2() + ": " + igual.nome1());
            saida.println("    Arquivo 1: " + dados(igual.exames1(), igual.convenios1(), igual.datas1()));
            saida.println("    Arquivo 2: " + dados(igual.exames2(), igual.convenios2(), igual.datas2()));
        }
        saida.println();
    }

    private static String dados(String exame, String convenio, String data) {
        StringBuilder texto = new StringBuilder();
        if ((exame != null && !exame.isBlank()) || (convenio != null && !convenio.isBlank())) {
            texto.append(" | exame: ").append(exame == null || exame.isBlank() ? "—" : exame)
                    .append(" | convênio: ").append(convenio == null || convenio.isBlank() ? "—" : convenio);
        }
        if (data != null && !data.isBlank()) {
            texto.append(" | data: ").append(data.strip());
        }
        return texto.toString();
    }

    private static String dados(List<String> exames, List<String> convenios, List<String> datas) {
        String textoExames = exames == null || exames.isEmpty() ? "—" : String.join("; ", exames);
        String textoConvenios = convenios == null || convenios.isEmpty() ? "—" : String.join("; ", convenios);
        String textoDatas = Datas.texto(datas);
        String base = "exames: " + textoExames + " | convênios: " + textoConvenios;
        return textoDatas.isEmpty() ? base : base + " | data: " + textoDatas;
    }

    private static void cabecalho(String titulo, int quantidade, PrintStream saida) {
        saida.println(SEPARADOR);
        saida.println(" " + titulo + " (" + quantidade + ")");
        saida.println(SEPARADOR);
    }

    private static String nomeFonte(FonteNomes fonte) {
        String nome = fonte.arquivo().getFileName().toString();
        return "resultado-anterior.csv".equals(nome)
                ? "Resultado anterior (congelado)"
                : nome;
    }

    private static String formatarPercentual(double valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(PT_BR);
        formato.setMinimumFractionDigits(1);
        formato.setMaximumFractionDigits(1);
        return formato.format(valor * 100.0) + "%";
    }
}
