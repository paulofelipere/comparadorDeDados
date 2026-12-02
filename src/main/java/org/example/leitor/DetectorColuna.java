package org.example.leitor;

import org.example.excecao.LeituraException;
import org.example.modelo.FonteNomes;
import org.example.modelo.LinhaTabela;
import org.example.modelo.RegistroNome;
import org.example.modelo.Tabela;
import org.example.modelo.TipoArquivo;
import org.example.texto.NormalizadorNome;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Escolhe a coluna que contém os nomes das pessoas e monta a lista de registros.
 *
 * <p>A coluna pode ser informada por nome ({@code --coluna1 "Nome"}) ou por
 * número, começando em 1 ({@code --coluna1 2}). Sem informação, o programa
 * tenta descobrir automaticamente pelo cabeçalho ("nome", "name", "cliente"...)
 * e, se não houver cabeçalho reconhecível, pelo conteúdo das colunas.</p>
 */
public final class DetectorColuna {

    private static final String[] TITULOS_CONHECIDOS = {
            "PESSOA", "CLIENTE", "COLABORADOR", "FUNCIONARIO", "TITULAR",
            "USUARIO", "ALUNO", "PARTICIPANTE", "MEMBRO", "CONTATO",
            "EMPREGADO", "ASSOCIADO", "BENEFICIARIO", "PACIENTE", "ESTUDANTE",
            "DISCENTE", "DOCENTE", "SERVIDOR", "FORNECEDOR", "VENDEDOR",
            "MOTORISTA", "INSCRITO", "CADASTRADO", "SEGURADO", "DEPENDENTE",
            "CONTRIBUINTE", "ELEITOR", "CANDIDATO"
    };

    /**
     * Termos que indicam que a coluna contém o nome de outra coisa (mãe, empresa,
     * cidade etc.) e não o nome da pessoa principal. Recebem pontuação baixa para
     * não serem escolhidos na detecção automática.
     */
    private static final String[] TERMOS_NAO_PESSOAIS = {
            "MAE", "PAI", "RESPONSAVEL", "SOCIAL", "FANTASIA", "EMPRESA",
            "COMPANY", "ORGANIZATION", "CIDADE", "CITY", "BAIRRO", "LOGRADOURO",
            "RUA", "ADDRESS", "EMAIL", "TELEFONE", "CELULAR", "CARGO",
            "DEPARTAMENTO", "MATRICULA", "CODIGO", "DOCUMENTO", "CPF", "CNPJ",
            "EXAME", "PROCEDIMENTO", "ATIVIDADE", "MOTHER", "FATHER"
    };

    private DetectorColuna() {
    }

    public static FonteNomes detectar(Tabela tabela, String especificacao, boolean semCabecalho,
                                      Path arquivo, TipoArquivo tipo) {
        List<LinhaTabela> linhas = tabela.linhas();
        if (linhas.isEmpty()) {
            throw new LeituraException("O arquivo não possui linhas: " + arquivo.toAbsolutePath());
        }

        LinhaTabela primeira = linhas.get(0);
        boolean porIndice = especificacao != null && especificacao.strip().matches("\\d+");

        int indice;
        String titulo;
        boolean temCabecalho;

        if (especificacao != null && !especificacao.isBlank() && !porIndice) {
            // Coluna informada pelo nome: a primeira linha é obrigatoriamente o cabeçalho.
            temCabecalho = true;
            indice = encontrarColunaPorNome(primeira, especificacao.strip(), arquivo);
            titulo = primeira.valor(indice);
        } else {
            temCabecalho = !semCabecalho && primeiraLinhaPareceCabecalho(primeira);

            if (porIndice) {
                indice = Integer.parseInt(especificacao.strip()) - 1;
                if (indice < 0) {
                    throw new LeituraException("O número da coluna deve ser maior ou igual a 1.");
                }
                validarIndice(linhas, indice, arquivo);
                titulo = temCabecalho ? primeira.valor(indice) : "";
            } else {
                int inicioDados = temCabecalho ? 1 : 0;
                indice = temCabecalho ? melhorColunaPeloCabecalho(primeira) : -1;
                if (indice < 0) {
                    indice = melhorColunaPeloConteudo(linhas, inicioDados, arquivo);
                }
                titulo = temCabecalho ? primeira.valor(indice) : "";
            }
        }

        int inicioDados = temCabecalho ? 1 : 0;
        int indiceExame = temCabecalho
                ? encontrarColunaPorTermos(primeira, indice, "EXAME", "PROCEDIMENTO", "ATIVIDADE")
                : -1;
        int indiceConvenio = temCabecalho
                ? encontrarColunaPorTermos(primeira, indice, "CONVENIO", "PLANO", "OPERADORA")
                : -1;
        if (temCabecalho && indiceConvenio < 0) {
            indiceConvenio = encontrarColunaPorTermos(primeira, indice, "CATEGORIA");
        }
        int indiceData = temCabecalho ? encontrarColunaData(primeira, indice) : -1;

        List<RegistroNome> registros = new ArrayList<>();
        for (int i = inicioDados; i < linhas.size(); i++) {
            LinhaTabela linha = linhas.get(i);
            String original = linha.valor(indice);
            if (original.isBlank()) {
                continue;
            }
            String normalizado = NormalizadorNome.normalizar(original);
            if (normalizado.isEmpty()) {
                continue;
            }
            String exame = indiceExame >= 0 ? linha.valor(indiceExame) : "";
            String convenio = indiceConvenio >= 0 ? linha.valor(indiceConvenio) : "";
            String data = indiceData >= 0 ? linha.valor(indiceData) : "";
            registros.add(new RegistroNome(original, normalizado, linha.numero(),
                    exame, convenio, data));
        }

        if (registros.isEmpty()) {
            throw new LeituraException("Nenhum nome foi encontrado na coluna " + (indice + 1)
                    + " de '" + arquivo.getFileName() + "'. Informe a coluna manualmente "
                    + "(--coluna1/--coluna2 no console ou campo \"Coluna\" na janela).");
        }

        String descricaoColuna = (titulo == null || titulo.isBlank())
                ? "coluna " + (indice + 1)
                : "\"" + titulo + "\" (coluna " + (indice + 1) + ")";

        return new FonteNomes(arquivo, tipo, tabela.nomeAba(), tabela.local(), descricaoColuna, registros);
    }

    private static void validarIndice(List<LinhaTabela> linhas, int indice, Path arquivo) {
        boolean existe = linhas.stream().anyMatch(linha -> indice < linha.largura());
        if (!existe) {
            throw new LeituraException("A coluna " + (indice + 1) + " não existe em '"
                    + arquivo.getFileName() + "'. O arquivo possui no máximo "
                    + linhas.stream().mapToInt(LinhaTabela::largura).max().orElse(0) + " coluna(s).");
        }
    }

    private static int encontrarColunaPorTermos(LinhaTabela cabecalho, int indiceNome, String... termos) {
        for (int i = 0; i < cabecalho.largura(); i++) {
            if (i == indiceNome) {
                continue;
            }
            String normalizado = NormalizadorNome.normalizar(cabecalho.valor(i));
            for (String termo : termos) {
                if (normalizado.contains(termo)) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * Procura a coluna de data do atendimento/exame, evitando "data de nascimento"
     * e outras datas cadastrais.
     */
    private static int encontrarColunaData(LinhaTabela cabecalho, int indiceNome) {
        int melhorIndice = -1;
        int melhorPontuacao = 0;
        for (int i = 0; i < cabecalho.largura(); i++) {
            if (i == indiceNome) {
                continue;
            }
            String normalizado = NormalizadorNome.normalizar(cabecalho.valor(i));
            if (normalizado.isEmpty() || normalizado.contains("NASC")) {
                continue;
            }
            int pontuacao = 0;
            boolean temData = normalizado.contains("DATA") || normalizado.contains("DATE")
                    || normalizado.equals("DT") || normalizado.startsWith("DT ");
            if (temData) {
                pontuacao = 60;
                if (normalizado.equals("DATA") || normalizado.equals("DATE")) {
                    pontuacao = 100;
                }
                if (normalizado.equals("DT") || normalizado.startsWith("DT ")) {
                    pontuacao = Math.max(pontuacao, 90);
                }
                if (normalizado.contains("ENTRADA")) {
                    pontuacao = 120;
                } else if (normalizado.contains("ATENDIMENTO") || normalizado.contains("EXAME")
                        || normalizado.contains("REALIZACAO") || normalizado.contains("PROCEDIMENTO")) {
                    pontuacao = 110;
                }
            }
            if (pontuacao > melhorPontuacao) {
                melhorPontuacao = pontuacao;
                melhorIndice = i;
            }
        }
        return melhorIndice;
    }

    private static int encontrarColunaPorNome(LinhaTabela cabecalho, String procurado, Path arquivo) {
        String alvo = NormalizadorNome.normalizar(procurado);
        int melhorIndice = -1;
        int melhorPontuacao = 0;

        for (int i = 0; i < cabecalho.largura(); i++) {
            String atual = NormalizadorNome.normalizar(cabecalho.valor(i));
            int pontuacao = 0;
            if (atual.equals(alvo)) {
                pontuacao = 100;
            } else if (atual.startsWith(alvo)) {
                pontuacao = 80;
            } else if (atual.contains(alvo)) {
                pontuacao = 60;
            }
            if (pontuacao > melhorPontuacao) {
                melhorPontuacao = pontuacao;
                melhorIndice = i;
            }
        }

        if (melhorIndice < 0) {
            StringBuilder disponiveis = new StringBuilder();
            for (int i = 0; i < cabecalho.largura(); i++) {
                String valor = cabecalho.valor(i);
                if (!valor.isBlank()) {
                    if (!disponiveis.isEmpty()) {
                        disponiveis.append(", ");
                    }
                    disponiveis.append('"').append(valor).append('"');
                }
            }
            throw new LeituraException("Coluna \"" + procurado + "\" não encontrada em '"
                    + arquivo.getFileName() + "'. Cabeçalho disponível: " + disponiveis);
        }
        return melhorIndice;
    }

    private static boolean primeiraLinhaPareceCabecalho(LinhaTabela primeira) {
        for (int i = 0; i < primeira.largura(); i++) {
            if (ehTituloConhecido(primeira.valor(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean ehTituloConhecido(String valor) {
        String normalizado = NormalizadorNome.normalizar(valor);
        if (normalizado.isEmpty()) {
            return false;
        }
        if (normalizado.contains("NOME") || normalizado.contains("NAME")) {
            return true;
        }
        for (String titulo : TITULOS_CONHECIDOS) {
            if (normalizado.equals(titulo)
                    || normalizado.startsWith(titulo + " ")
                    || normalizado.endsWith(" " + titulo)) {
                return true;
            }
        }
        return false;
    }

    private static int melhorColunaPeloCabecalho(LinhaTabela cabecalho) {
        int melhorIndice = -1;
        int melhorPontuacao = 0;
        for (int i = 0; i < cabecalho.largura(); i++) {
            int pontuacao = pontuarTitulo(cabecalho.valor(i));
            if (pontuacao >= 20 && pontuacao > melhorPontuacao) {
                melhorPontuacao = pontuacao;
                melhorIndice = i;
            }
        }
        return melhorIndice;
    }

    private static int pontuarTitulo(String valor) {
        String normalizado = NormalizadorNome.normalizar(valor);
        if (normalizado.isEmpty()) {
            return 0;
        }
        for (String termo : TERMOS_NAO_PESSOAIS) {
            if (normalizado.contains(termo)) {
                return 1;
            }
        }
        if (normalizado.equals("NOME") || normalizado.equals("NAME")
                || normalizado.equals("NOME COMPLETO") || normalizado.equals("FULL NAME")) {
            return 100;
        }
        if (normalizado.startsWith("NOME") || normalizado.startsWith("NAME")) {
            return 90;
        }
        if (normalizado.contains("NOME") || normalizado.contains("NAME")) {
            return 80;
        }
        for (String titulo : TITULOS_CONHECIDOS) {
            if (normalizado.contains(titulo)) {
                return 60;
            }
        }
        return 0;
    }

    private static int melhorColunaPeloConteudo(List<LinhaTabela> linhas, int inicioDados, Path arquivo) {
        int largura = linhas.stream().mapToInt(LinhaTabela::largura).max().orElse(0);
        int melhorIndice = -1;
        double melhorProporcao = 0.0;
        int melhorQuantidade = 0;

        for (int coluna = 0; coluna < largura; coluna++) {
            int naoVazios = 0;
            int parecemNomes = 0;
            for (int i = inicioDados; i < linhas.size() && naoVazios < 100; i++) {
                String valor = linhas.get(i).valor(coluna);
                if (valor.isBlank()) {
                    continue;
                }
                naoVazios++;
                if (pareceNome(valor)) {
                    parecemNomes++;
                }
            }
            if (naoVazios == 0) {
                continue;
            }
            double proporcao = (double) parecemNomes / naoVazios;
            if (proporcao > melhorProporcao
                    || (Math.abs(proporcao - melhorProporcao) < 1e-9 && naoVazios > melhorQuantidade)) {
                melhorProporcao = proporcao;
                melhorQuantidade = naoVazios;
                melhorIndice = coluna;
            }
        }

        if (melhorIndice < 0 || melhorProporcao <= 0.0) {
            throw new LeituraException("Não foi possível identificar automaticamente a coluna de nomes em '"
                    + arquivo.getFileName() + "'. Informe a coluna manualmente "
                    + "(--coluna1/--coluna2 no console ou campo \"Coluna\" na janela).");
        }
        return melhorIndice;
    }

    /**
     * Heurística: considera que um valor parece nome de pessoa quando tem pelo menos
     * duas palavras formadas apenas por letras (com ponto, apóstrofo ou hífen),
     * sem números, e-mails ou URLs.
     */
    static boolean pareceNome(String valor) {
        String texto = valor == null ? "" : valor.strip();
        if (texto.isEmpty() || texto.length() > 120) {
            return false;
        }
        if (texto.contains("@") || texto.contains("/") || texto.contains("\\")
                || texto.contains(":") || texto.toLowerCase(Locale.ROOT).contains("http")) {
            return false;
        }

        String[] palavras = texto.split("\\s+");
        if (palavras.length < 2 || palavras.length > 8) {
            return false;
        }

        int palavrasValidas = 0;
        for (String palavra : palavras) {
            String limpa = palavra.replaceAll("[.'-]", "");
            if (limpa.isEmpty()) {
                continue;
            }
            boolean somenteLetras = limpa.codePoints().allMatch(Character::isLetter);
            if (!somenteLetras) {
                return false;
            }
            if (limpa.codePointCount(0, limpa.length()) >= 2) {
                palavrasValidas++;
            }
        }
        return palavrasValidas >= 2;
    }
}
