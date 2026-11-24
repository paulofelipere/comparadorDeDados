package org.example.cli;

import org.example.leitor.DetectorCodificacao;
import org.example.modelo.TipoArquivo;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Opções de linha de comando.
 */
public record Configuracao(
        Path arquivo1,
        Path arquivo2,
        TipoArquivo tipo1,
        TipoArquivo tipo2,
        String coluna1,
        String coluna2,
        String aba1,
        String aba2,
        Character delimitador,
        Charset codificacao,
        double limiar,
        boolean usarSimilaridade,
        boolean mostrarIguais,
        boolean semCabecalho1,
        boolean semCabecalho2,
        boolean todasAbas,
        Path relatorio,
        boolean gerarExemplos,
        Path diretorioExemplos,
        boolean ajuda) {

    public static final double LIMIAR_PADRAO = 0.88;

    private static final Set<String> OPCOES_COM_VALOR = Set.of(
            "--tipo1", "--tipo2", "--coluna1", "--coluna2", "--aba1", "--aba2",
            "--delimitador", "--encoding", "--codificacao", "--limiar", "--relatorio",
            "--dir-exemplos");

    public static Configuracao analisar(String[] argumentos) {
        List<String> posicionais = new ArrayList<>();
        TipoArquivo tipo1 = null;
        TipoArquivo tipo2 = null;
        String coluna1 = null;
        String coluna2 = null;
        String aba1 = null;
        String aba2 = null;
        Character delimitador = null;
        Charset codificacao = null;
        double limiar = LIMIAR_PADRAO;
        boolean usarSimilaridade = true;
        boolean mostrarIguais = false;
        boolean semCabecalho1 = false;
        boolean semCabecalho2 = false;
        boolean todasAbas = false;
        Path relatorio = null;
        boolean gerarExemplos = false;
        Path diretorioExemplos = Path.of("dados");
        boolean ajuda = false;
        boolean fimDasOpcoes = false;

        for (int i = 0; i < argumentos.length; i++) {
            String argumento = argumentos[i];
            if (fimDasOpcoes) {
                posicionais.add(argumento);
                continue;
            }
            if (argumento.equals("--")) {
                fimDasOpcoes = true;
                continue;
            }
            if (!argumento.startsWith("-") || argumento.equals("-")) {
                posicionais.add(argumento);
                continue;
            }

            String opcao = argumento;
            String valor = null;
            int sinalIgual = argumento.indexOf('=');
            if (sinalIgual > 0) {
                opcao = argumento.substring(0, sinalIgual);
                valor = argumento.substring(sinalIgual + 1);
            }

            if (OPCOES_COM_VALOR.contains(opcao) && valor == null) {
                if (i + 1 >= argumentos.length) {
                    throw new IllegalArgumentException("A opção " + opcao + " precisa de um valor.");
                }
                valor = argumentos[++i];
            }

            switch (opcao) {
                case "-h", "--ajuda", "--help" -> ajuda = true;
                case "--sem-similaridade", "--sem-fuzzy" -> usarSimilaridade = false;
                case "--mostrar-iguais" -> mostrarIguais = true;
                case "--sem-cabecalho1" -> semCabecalho1 = true;
                case "--sem-cabecalho2" -> semCabecalho2 = true;
                case "--todas-abas" -> todasAbas = true;
                case "--gerar-exemplos" -> gerarExemplos = true;
                case "--tipo1" -> tipo1 = TipoArquivo.porNome(valor);
                case "--tipo2" -> tipo2 = TipoArquivo.porNome(valor);
                case "--coluna1" -> coluna1 = valor;
                case "--coluna2" -> coluna2 = valor;
                case "--aba1" -> aba1 = valor;
                case "--aba2" -> aba2 = valor;
                case "--delimitador" -> delimitador = delimitador(valor);
                case "--encoding", "--codificacao" -> codificacao = DetectorCodificacao.porNome(valor);
                case "--limiar" -> limiar = limiar(valor);
                case "--relatorio" -> relatorio = Path.of(valor);
                case "--dir-exemplos" -> diretorioExemplos = Path.of(valor);
                default -> throw new IllegalArgumentException("Opção desconhecida: " + opcao);
            }
        }

        if (posicionais.size() > 2) {
            throw new IllegalArgumentException("Foram informados mais de dois arquivos. "
                    + "Use exatamente dois arquivos.");
        }

        Path arquivo1 = posicionais.isEmpty() ? null : Path.of(posicionais.get(0));
        Path arquivo2 = posicionais.size() < 2 ? null : Path.of(posicionais.get(1));

        if (!ajuda && !gerarExemplos) {
            if (arquivo1 == null || arquivo2 == null) {
                throw new IllegalArgumentException("Informe os dois arquivos. "
                        + "Exemplo: java -jar leituracsv.jar arquivo1.csv arquivo2.csv");
            }
            if (arquivo1.equals(arquivo2)) {
                throw new IllegalArgumentException("Os dois arquivos informados são iguais: " + arquivo1);
            }
        }

        return new Configuracao(arquivo1, arquivo2, tipo1, tipo2, coluna1, coluna2, aba1, aba2,
                delimitador, codificacao, limiar, usarSimilaridade, mostrarIguais,
                semCabecalho1, semCabecalho2, todasAbas, relatorio,
                gerarExemplos, diretorioExemplos, ajuda);
    }

    private static Character delimitador(String valor) {
        String texto = valor.strip();
        if (texto.equalsIgnoreCase("tab") || texto.equals("\\t")) {
            return '\t';
        }
        if (texto.length() != 1) {
            throw new IllegalArgumentException("O delimitador deve ter exatamente um caractere "
                    + "(por exemplo: ';', ',' ou tab).");
        }
        return texto.charAt(0);
    }

    private static double limiar(String valor) {
        String texto = valor.strip().replace(',', '.');
        double numero;
        try {
            numero = Double.parseDouble(texto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Limiar inválido: " + valor
                    + ". Use um número entre 0 e 1 (ex.: 0.88).");
        }
        if (numero > 1.0 && numero <= 100.0) {
            numero = numero / 100.0;
        }
        if (numero <= 0.0 || numero > 1.0) {
            throw new IllegalArgumentException("O limiar deve estar entre 0 e 1 (ex.: 0.88).");
        }
        return numero;
    }
}
