package org.example.servico;

import org.example.comparacao.ComparacaoMultipla;
import org.example.comparacao.ComparadorNomes;
import org.example.comparacao.ResultadoComparacao;
import org.example.excecao.LeituraException;
import org.example.leitor.DetectorColuna;
import org.example.leitor.LeitorCsv;
import org.example.leitor.LeitorXlsx;
import org.example.modelo.FonteNomes;
import org.example.modelo.Tabela;
import org.example.modelo.TipoArquivo;
import org.example.texto.NormalizadorNome;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Executa a comparação completa: lê os dois arquivos, escolhe a coluna de nomes e compara.
 *
 * <p>Quando {@code todasAbas} está ativo e um arquivo é XLSX, todas as suas abas são lidas.
 * As abas são pareadas pelo nome; as que não tiverem nome correspondente são pareadas pela
 * ordem e as excedentes são informadas em {@link ComparacaoMultipla#avisos()}.</p>
 */
public final class ServicoComparacao {

    private ServicoComparacao() {
    }

    public static ComparacaoMultipla comparar(ParametrosComparacao parametros) {
        List<String> avisos = new ArrayList<>();

        List<FonteNomes> fontes1 = lerFontes(parametros.arquivo1(), parametros.tipo1(),
                parametros.coluna1(), parametros.aba1(), parametros.delimitador(),
                parametros.codificacao(), parametros.semCabecalho1(), parametros.todasAbas(),
                avisos, 1);
        List<FonteNomes> fontes2 = lerFontes(parametros.arquivo2(), parametros.tipo2(),
                parametros.coluna2(), parametros.aba2(), parametros.delimitador(),
                parametros.codificacao(), parametros.semCabecalho2(), parametros.todasAbas(),
                avisos, 2);

        List<ParFontes> pares = parear(fontes1, fontes2, parametros.todasAbas(), avisos);
        if (pares.isEmpty()) {
            throw new LeituraException("Nenhuma aba pôde ser comparada. Verifique os arquivos e as abas informadas.");
        }

        ComparadorNomes comparador = new ComparadorNomes(parametros.limiar(), parametros.usarSimilaridade());
        List<ResultadoComparacao> resultados = new ArrayList<>(pares.size());
        for (ParFontes par : pares) {
            resultados.add(comparador.comparar(par.origem1(), par.origem2()));
        }
        return new ComparacaoMultipla(resultados, avisos);
    }

    /**
     * Executa vários pares de comparação e junta os resultados em um único relatório.
     * Cada par recebe um prefixo no rótulo, por exemplo {@code "1 x 3"}.
     */
    public static ComparacaoMultipla compararPares(List<ParametrosComparacao> pares,
                                                   List<String> prefixos) {
        if (pares.size() != prefixos.size()) {
            throw new IllegalArgumentException("A quantidade de pares e de prefixos deve ser a mesma.");
        }
        if (pares.isEmpty()) {
            throw new IllegalArgumentException("Informe ao menos um par de arquivos para comparar.");
        }

        List<ResultadoComparacao> resultados = new ArrayList<>();
        List<String> avisos = new ArrayList<>();
        List<String> rotulos = new ArrayList<>();

        for (int i = 0; i < pares.size(); i++) {
            String prefixo = prefixos.get(i);
            ComparacaoMultipla parcial = comparar(pares.get(i));
            for (int j = 0; j < parcial.resultados().size(); j++) {
                resultados.add(parcial.resultados().get(j));
                rotulos.add(prefixo + " — " + parcial.rotulo(j));
            }
            for (String aviso : parcial.avisos()) {
                avisos.add(prefixo + ": " + aviso);
            }
        }

        return new ComparacaoMultipla(resultados, avisos, rotulos);
    }

    private static List<FonteNomes> lerFontes(Path arquivo, TipoArquivo tipo, String coluna, String aba,
                                              Character delimitador, Charset codificacao,
                                              boolean semCabecalho, boolean todasAbas,
                                              List<String> avisos, int numeroArquivo) {
        if (tipo == TipoArquivo.CSV) {
            Tabela tabela = LeitorCsv.ler(arquivo, delimitador, codificacao);
            return List.of(DetectorColuna.detectar(tabela, coluna, semCabecalho, arquivo, tipo));
        }

        if (!todasAbas) {
            Tabela tabela = LeitorXlsx.ler(arquivo, aba);
            return List.of(DetectorColuna.detectar(tabela, coluna, semCabecalho, arquivo, tipo));
        }

        List<Tabela> tabelas = LeitorXlsx.lerTodasAbas(arquivo);
        List<FonteNomes> fontes = new ArrayList<>();
        for (Tabela tabela : tabelas) {
            try {
                fontes.add(DetectorColuna.detectar(tabela, coluna, semCabecalho, arquivo, tipo));
            } catch (LeituraException e) {
                avisos.add("Aba \"" + tabela.nomeAba() + "\" do arquivo " + numeroArquivo
                        + " ignorada: " + e.getMessage());
            }
        }
        if (fontes.isEmpty()) {
            throw new LeituraException("Nenhuma aba do arquivo " + numeroArquivo
                    + " possui uma coluna de nomes reconhecível. Informe a coluna manualmente.");
        }
        return fontes;
    }

    private static List<ParFontes> parear(List<FonteNomes> fontes1, List<FonteNomes> fontes2,
                                          boolean todasAbas, List<String> avisos) {
        if (!todasAbas || (fontes1.size() == 1 && fontes2.size() == 1)) {
            return List.of(new ParFontes(fontes1.get(0), fontes2.get(0)));
        }

        if (fontes1.size() == 1) {
            FonteNomes primeira = fontes1.get(0);
            return fontes2.stream().map(segunda -> new ParFontes(primeira, segunda)).toList();
        }
        if (fontes2.size() == 1) {
            FonteNomes segunda = fontes2.get(0);
            return fontes1.stream().map(primeira -> new ParFontes(primeira, segunda)).toList();
        }

        List<FonteNomes> disponiveis2 = new ArrayList<>(fontes2);
        List<ParFontes> pares = new ArrayList<>();
        List<FonteNomes> sobra1 = new ArrayList<>();

        for (FonteNomes primeira : fontes1) {
            FonteNomes segunda = removerPorAba(disponiveis2, primeira.aba());
            if (segunda != null) {
                pares.add(new ParFontes(primeira, segunda));
            } else {
                sobra1.add(primeira);
            }
        }

        int minimo = Math.min(sobra1.size(), disponiveis2.size());
        for (int i = 0; i < minimo; i++) {
            pares.add(new ParFontes(sobra1.get(i), disponiveis2.get(i)));
        }
        for (int i = minimo; i < sobra1.size(); i++) {
            avisos.add("Aba \"" + sobra1.get(i).rotuloOrigem()
                    + "\" do arquivo 1 não tem correspondente no arquivo 2 e não foi comparada.");
        }
        for (int i = minimo; i < disponiveis2.size(); i++) {
            avisos.add("Aba \"" + disponiveis2.get(i).rotuloOrigem()
                    + "\" do arquivo 2 não tem correspondente no arquivo 1 e não foi comparada.");
        }

        return pares;
    }

    private static FonteNomes removerPorAba(List<FonteNomes> fontes, String aba) {
        String chave = NormalizadorNome.normalizar(aba);
        for (int i = 0; i < fontes.size(); i++) {
            if (NormalizadorNome.normalizar(fontes.get(i).aba()).equals(chave)) {
                return fontes.remove(i);
            }
        }
        return null;
    }

    private record ParFontes(FonteNomes origem1, FonteNomes origem2) {
    }
}
