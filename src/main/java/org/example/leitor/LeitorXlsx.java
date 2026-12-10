package org.example.leitor;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.example.excecao.LeituraException;
import org.example.modelo.LinhaTabela;
import org.example.modelo.Tabela;
import org.example.texto.NormalizadorNome;
import org.example.util.CriptografiaTemporarios;
import org.example.util.LimpezaTemporarios;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Leitor de um arquivo de planilha, usado pelo fallback de arquivo em uso. */
@FunctionalInterface
interface LeitorPlanilha<T> {
    T ler(InputStream entrada) throws IOException;
}

/**
 * Lê uma planilha .xlsx (ou .xls) usando Apache POI.
 */
public final class LeitorXlsx {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private LeitorXlsx() {
    }

    /** Lê uma única aba (a informada, por nome/número, ou a primeira). */
    public static Tabela ler(Path arquivo, String abaInformada) {
        validarArquivo(arquivo);
        try {
            return lerComFallback(arquivo, entrada -> lerAba(entrada, arquivo, abaInformada));
        } catch (IOException | RuntimeException e) {
            throw traduzirErro(arquivo, e);
        }
    }

    private static Tabela lerAba(InputStream entrada, Path arquivo, String abaInformada)
            throws IOException {
        try (Workbook pasta = WorkbookFactory.create(entrada)) {
            Sheet folha = selecionarAba(pasta, abaInformada);
            Tabela tabela = lerFolha(folha);
            if (tabela.linhas().isEmpty()) {
                throw new LeituraException("A aba '" + folha.getSheetName() + "' não contém dados: "
                        + arquivo.toAbsolutePath());
            }
            return tabela;
        }
    }

    /**
     * Lê todas as abas que possuem dados. Abas vazias são ignoradas.
     */
    public static List<Tabela> lerTodasAbas(Path arquivo) {
        validarArquivo(arquivo);
        try {
            return lerComFallback(arquivo, entrada -> lerTodasAbasArquivo(entrada, arquivo));
        } catch (IOException | RuntimeException e) {
            throw traduzirErro(arquivo, e);
        }
    }

    private static List<Tabela> lerTodasAbasArquivo(InputStream entrada, Path arquivo)
            throws IOException {
        try (Workbook pasta = WorkbookFactory.create(entrada)) {
            List<Tabela> tabelas = new ArrayList<>();
            for (int i = 0; i < pasta.getNumberOfSheets(); i++) {
                Tabela tabela = lerFolha(pasta.getSheetAt(i));
                if (!tabela.linhas().isEmpty()) {
                    tabelas.add(tabela);
                }
            }
            if (tabelas.isEmpty()) {
                throw new LeituraException("A planilha não contém abas com dados: "
                        + arquivo.toAbsolutePath());
            }
            return List.copyOf(tabelas);
        }
    }

    /** Lista os nomes das abas, na ordem da planilha. */
    public static List<String> listarAbas(Path arquivo) {
        validarArquivo(arquivo);
        try {
            return lerComFallback(arquivo, entrada -> listarAbasArquivo(entrada, arquivo));
        } catch (IOException | RuntimeException e) {
            throw traduzirErro(arquivo, e);
        }
    }

    private static List<String> listarAbasArquivo(InputStream entrada, Path arquivo)
            throws IOException {
        try (Workbook pasta = WorkbookFactory.create(entrada)) {
            List<String> nomes = new ArrayList<>();
            for (int i = 0; i < pasta.getNumberOfSheets(); i++) {
                nomes.add(pasta.getSheetName(i));
            }
            return List.copyOf(nomes);
        }
    }

    /**
     * Executa a leitura no arquivo original. Quando ele está aberto em outro programa
     * (Excel, LibreOffice etc.) e a leitura direta falha, tenta ler uma cópia temporária.
     */
    static <T> T lerComFallback(Path arquivo, LeitorPlanilha<T> leitor) throws IOException {
        try (InputStream entrada = Files.newInputStream(arquivo)) {
            return leitor.ler(entrada);
        } catch (IOException | RuntimeException erro) {
            if (!pareceArquivoEmUso(erro) && !temCausaIOException(erro)) {
                throw erro;
            }
            Path copia = copiarParaTemporario(arquivo);
            try (InputStream entrada = new ByteArrayInputStream(
                    CriptografiaTemporarios.decifrar(copia))) {
                return leitor.ler(entrada);
            } finally {
                try {
                    Files.deleteIfExists(copia);
                } catch (IOException ignorado) {
                    // A cópia temporária será removida pelo sistema operacional.
                }
            }
        }
    }

    private static Path copiarParaTemporario(Path origem) throws IOException {
        String nome = origem.getFileName().toString();
        int ponto = nome.lastIndexOf('.');
        String sufixo = ponto >= 0 ? nome.substring(ponto) : ".xlsx";

        Path copia = LimpezaTemporarios.criarArquivoTemporario(sufixo);
        copia.toFile().deleteOnExit();
        try {
            CriptografiaTemporarios.criptografar(origem, copia);
            return copia;
        } catch (IOException e) {
            Files.deleteIfExists(copia);
            throw new IOException("O arquivo '" + nome + "' está aberto em outro programa "
                    + "(Excel, LibreOffice etc.) e não pôde ser lido. Feche-o ou salve uma cópia "
                    + "e tente novamente. Detalhe: " + e.getMessage(), e);
        }
    }

    private static boolean temCausaIOException(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (atual instanceof IOException) {
                return true;
            }
        }
        return false;
    }

    /** Heurística para reconhecer mensagens de arquivo bloqueado/em uso. */
    private static boolean pareceArquivoEmUso(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (atual instanceof AccessDeniedException) {
                return true;
            }
            if (atual instanceof FileSystemException sistema) {
                if (contemIndicio(sistema.getReason()) || contemIndicio(sistema.getFile())) {
                    return true;
                }
            }
            if (contemIndicio(atual.getMessage())) {
                return true;
            }
        }
        return false;
    }

    private static boolean contemIndicio(String texto) {
        if (texto == null) {
            return false;
        }
        String mensagem = texto.toLowerCase(Locale.ROOT);
        return mensagem.contains("being used by another process")
                || mensagem.contains("used by another process")
                || mensagem.contains("cannot access the file")
                || mensagem.contains("sharing violation")
                || mensagem.contains("outro processo")
                || mensagem.contains("sendo usado")
                || mensagem.contains("em uso")
                || mensagem.contains("bloqueado")
                || mensagem.contains("bloqueada");
    }

    private static void validarArquivo(Path arquivo) {
        if (!Files.isRegularFile(arquivo)) {
            throw new LeituraException("Arquivo de planilha não encontrado: " + arquivo.toAbsolutePath());
        }
    }

    private static RuntimeException traduzirErro(Path arquivo, Exception e) {
        if (e instanceof LeituraException leitura) {
            return leitura;
        }
        return new LeituraException("Não foi possível ler a planilha '" + arquivo + "': "
                + e.getMessage(), e);
    }

    private static Tabela lerFolha(Sheet folha) {
        DataFormatter formatador = new DataFormatter(PT_BR);
        FormulaEvaluator avaliador = folha.getWorkbook().getCreationHelper().createFormulaEvaluator();

        List<LinhaTabela> linhas = new ArrayList<>();
        for (Row linha : folha) {
            int ultimaCelula = linha.getLastCellNum();
            if (ultimaCelula < 0) {
                continue;
            }
            List<String> celulas = new ArrayList<>(ultimaCelula);
            for (int coluna = 0; coluna < ultimaCelula; coluna++) {
                Cell celula = linha.getCell(coluna, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                celulas.add(celula == null ? "" : formatar(formatador, avaliador, celula));
            }
            if (celulas.stream().allMatch(String::isBlank)) {
                continue;
            }
            // Linhas do Excel são 1-based para o usuário.
            linhas.add(new LinhaTabela(linha.getRowNum() + 1, celulas));
        }

        return new Tabela("aba \"" + folha.getSheetName() + "\"", folha.getSheetName(), linhas);
    }

    private static Sheet selecionarAba(Workbook pasta, String abaInformada) {
        if (abaInformada == null || abaInformada.isBlank()) {
            return pasta.getSheetAt(0);
        }

        String referencia = abaInformada.strip();
        if (referencia.matches("\\d+")) {
            int indice = Integer.parseInt(referencia) - 1;
            if (indice < 0 || indice >= pasta.getNumberOfSheets()) {
                throw new LeituraException("Aba " + referencia + " inválida. A planilha possui "
                        + pasta.getNumberOfSheets() + " aba(s): " + descreverAbas(pasta));
            }
            return pasta.getSheetAt(indice);
        }

        for (int i = 0; i < pasta.getNumberOfSheets(); i++) {
            Sheet folha = pasta.getSheetAt(i);
            if (NormalizadorNome.normalizar(folha.getSheetName()).equals(NormalizadorNome.normalizar(referencia))) {
                return folha;
            }
        }
        throw new LeituraException("Aba \"" + referencia + "\" não encontrada. Abas disponíveis: "
                + descreverAbas(pasta));
    }

    private static String descreverAbas(Workbook pasta) {
        StringBuilder nomes = new StringBuilder();
        for (int i = 0; i < pasta.getNumberOfSheets(); i++) {
            if (i > 0) {
                nomes.append(", ");
            }
            nomes.append('"').append(pasta.getSheetName(i)).append('"');
        }
        return nomes.toString();
    }

    private static String formatar(DataFormatter formatador, FormulaEvaluator avaliador, Cell celula) {
        try {
            return formatador.formatCellValue(celula, avaliador);
        } catch (RuntimeException e) {
            return "";
        }
    }
}
