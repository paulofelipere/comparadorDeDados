package org.example.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.excel.EstilosPlanilha;
import org.example.texto.NormalizadorNome;
import technology.tabula.ObjectExtractor;
import technology.tabula.Page;
import technology.tabula.RectangularTextContainer;
import technology.tabula.Table;
import technology.tabula.extractors.BasicExtractionAlgorithm;
import technology.tabula.extractors.SpreadsheetExtractionAlgorithm;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reconhece relatórios de atendimentos em PDF e extrai paciente, exame e convênio.
 *
 * <p>Formatos reconhecidos:</p>
 * <ul>
 *   <li><b>SUS</b> — "Recepção de Exames", com linhas de paciente e exames indentados;
 *       o convênio é preenchido como "SUS";</li>
 *   <li><b>SUS agrupado</b> — "Recepção de Exames" agrupada por exame e usuário, com
 *       quantidade e data em linhas separadas;</li>
 *   <li><b>SUS agrupado sem data</b> — mesmo layout, mas sem a coluna de data;</li>
 *   <li><b>Rx</b> — "Controle de exames", com colunas Nome do Paciente, Exame, Data e
 *       Convênio.</li>
 * </ul>
 */
public final class ExtratorAtendimentosPdf {

    private static final Pattern LINHA_SUS =
            Pattern.compile("^\\s*(\\d+)\\s*-\\s*(.+?)\\s+(\\d+)\\s*$");

    private static final String[] TERMOS_EXAME = {
            "RADIOGRAFIA", "HOLTER", "TESTE", "MONITORIZACAO", "MAPA",
            "ELETROCARDIOGRAMA", "ELETRENCEFALOGRAMA", "ULTRASSONOGRAFIA",
            "TOMOGRAFIA", "RESSONANCIA", "MAMOGRAFIA", "DENSITOMETRIA",
            "ENDOSCOPIA", "COLONOSCOPIA", "ESPIROMETRIA", "CINTILOGRAFIA",
            "PATOLOGIA", "ANATOMIA", "CONSULTA", "PROCEDIMENTO"
    };

    static {
        Logger.getLogger("org.apache.pdfbox").setLevel(Level.SEVERE);
        Logger.getLogger("technology.tabula").setLevel(Level.SEVERE);
    }

    private ExtratorAtendimentosPdf() {
    }

    /** Identifica se o PDF é um dos relatórios de atendimentos suportados. */
    public static Optional<FormatoAtendimento> detectar(Path arquivoPdf) {
        try (PDDocument documento = PDDocument.load(arquivoPdf.toFile())) {
            PDFTextStripper extrator = new PDFTextStripper();
            extrator.setSortByPosition(true);
            extrator.setStartPage(1);
            extrator.setEndPage(Math.min(3, documento.getNumberOfPages()));
            String texto = NormalizadorNome.normalizar(extrator.getText(documento));

            if (texto.contains("AGRUPAMENTO EXAME E USUARIO E DATA")
                    || texto.contains("QUANTIDADEDESCRICAO DO PROCEDIMENTO")) {
                return Optional.of(FormatoAtendimento.SUS_AGRUPADO);
            }
            if (texto.contains("AGRUPAMENTO EXAME E USUARIO")) {
                return Optional.of(FormatoAtendimento.SUS_AGRUPADO_SEM_DATA);
            }
            if (texto.contains("AGRUPAMENTO USUARIO E EXAME")
                    || (texto.contains("RECEPCAO DE EXAMES") && texto.contains("EXAME PROCEDIMENTO"))) {
                return Optional.of(FormatoAtendimento.SUS);
            }
            if (texto.contains("NOME DO PACIENTE")
                    && texto.contains("CONVENIO")
                    && texto.contains("EXAME")
                    && (texto.contains("DATA REALIZACAO") || texto.contains("RX UNIT"))) {
                return Optional.of(FormatoAtendimento.RX);
            }
            if (texto.contains("UNIT RAIO X") && texto.contains("COMPETENCIA")
                    && texto.contains("VALOR BRUTO")) {
                return Optional.of(FormatoAtendimento.RX_UNIT);
            }
        } catch (IOException | RuntimeException ignored) {
            // Não é um formato reconhecido; o conversor genérico tratará o arquivo.
        }
        return Optional.empty();
    }

    public static ResultadoConversao converter(Path arquivoPdf, Path arquivoXlsx,
                                               FormatoAtendimento formato) {
        try (PDDocument documento = PDDocument.load(arquivoPdf.toFile());
             XSSFWorkbook livro = new XSSFWorkbook()) {

            List<Atendimento> atendimentos = switch (formato) {
                case SUS -> extrairSus(documento);
                case SUS_AGRUPADO -> extrairSusAgrupado(documento);
                case SUS_AGRUPADO_SEM_DATA -> extrairSusAgrupadoSemData(documento);
                case RX -> extrairRx(documento);
                case RX_UNIT -> extrairRxUnit(documento);
            };

            if (atendimentos.isEmpty()) {
                throw new ConversaoException("O formato do relatório foi reconhecido, mas nenhum "
                        + "atendimento pôde ser extraído. Verifique se o PDF contém texto selecionável.");
            }

            escrever(livro, atendimentos);

            Path pai = arquivoXlsx.toAbsolutePath().getParent();
            if (pai != null) {
                Files.createDirectories(pai);
            }
            try (OutputStream saida = Files.newOutputStream(arquivoXlsx)) {
                livro.write(saida);
            }

            return new ResultadoConversao(arquivoPdf, arquivoXlsx,
                    documento.getNumberOfPages(), 1, atendimentos.size());
        } catch (InvalidPasswordException e) {
            throw new ConversaoException("O PDF está protegido por senha e não pode ser convertido.", e);
        } catch (IOException | RuntimeException e) {
            if (e instanceof ConversaoException conversao) {
                throw conversao;
            }
            throw new ConversaoException("Não foi possível extrair os atendimentos do PDF '"
                    + arquivoPdf + "': " + e.getMessage(), e);
        }
    }

    private static List<Atendimento> extrairSus(PDDocument documento) throws IOException {
        List<Atendimento> atendimentos = new ArrayList<>();
        PDFTextStripper extrator = new PDFTextStripper();
        extrator.setSortByPosition(true);

        String pacienteAtual = null;
        String codigoPacienteAtual = null;

        for (int pagina = 1; pagina <= documento.getNumberOfPages(); pagina++) {
            extrator.setStartPage(pagina);
            extrator.setEndPage(pagina);

            for (String bruta : extrator.getText(documento).split("\\R")) {
                String linha = bruta.replace('\u00A0', ' ');
                if (linha.isBlank()) {
                    continue;
                }

                Matcher linhaSus = LINHA_SUS.matcher(linha);
                if (!linhaSus.matches()) {
                    continue;
                }

                String codigo = linhaSus.group(1);
                String descricao = limpar(linhaSus.group(2));
                if (descricao.isEmpty()) {
                    continue;
                }

                boolean indentada = Character.isWhitespace(linha.charAt(0));
                if (indentada || pareceExame(descricao)) {
                    if (pacienteAtual != null) {
                        atendimentos.add(new Atendimento(
                                pacienteAtual,
                                descricao,
                                "SUS",
                                "",
                                codigoPacienteAtual,
                                codigo,
                                linhaSus.group(3),
                                pagina));
                    }
                } else {
                    pacienteAtual = descricao;
                    codigoPacienteAtual = codigo;
                }
            }
        }
        return atendimentos;
    }

    /**
     * Relatório "Recepção de Exames" agrupado por exame e usuário, com a
     * quantidade e a data em linhas separadas.
     */
    private static List<Atendimento> extrairSusAgrupado(PDDocument documento) throws IOException {
        List<Atendimento> atendimentos = new ArrayList<>();
        PDFTextStripper extrator = new PDFTextStripper();
        extrator.setSortByPosition(true);

        Pattern pacienteOuProcedimento =
                Pattern.compile("^\\s*(\\d+)\\s*-\\s*([\\p{L}].*?)\\s+(\\d+)\\s*$");
        Pattern data = Pattern.compile("^\\s*(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+(\\d+)\\s*$");
        Pattern exame = Pattern.compile("^\\s*([\\p{L}].*?)\\s+(\\d+)\\s*$");

        String exameAtual = "";
        String codigoExame = "";
        String quantidade = "";
        String pacienteAtual = null;
        String codigoPaciente = null;

        for (int pagina = 1; pagina <= documento.getNumberOfPages(); pagina++) {
            extrator.setStartPage(pagina);
            extrator.setEndPage(pagina);

            for (String bruta : extrator.getText(documento).split("\\R")) {
                String linha = bruta.replace('\u00A0', ' ');
                if (linha.isBlank()) {
                    continue;
                }

                Matcher mPaciente = pacienteOuProcedimento.matcher(linha);
                if (mPaciente.matches()) {
                    String descricao = limpar(mPaciente.group(2));
                    String codigo = mPaciente.group(1);
                    String numeroFinal = mPaciente.group(3);
                    if (pareceExame(descricao)) {
                        exameAtual = descricao;
                        codigoExame = numeroFinal.length() > 1
                                ? numeroFinal + codigo : codigo;
                    } else {
                        pacienteAtual = descricao;
                        codigoPaciente = codigo;
                        quantidade = numeroFinal;
                    }
                    continue;
                }

                Matcher mData = data.matcher(linha);
                if (mData.matches()) {
                    if (pacienteAtual != null && !exameAtual.isEmpty()) {
                        quantidade = mData.group(2);
                        atendimentos.add(new Atendimento(
                                pacienteAtual, exameAtual, "SUS", mData.group(1),
                                codigoPaciente, codigoExame, quantidade, pagina));
                    }
                    pacienteAtual = null;
                    codigoPaciente = null;
                    continue;
                }

                Matcher mExame = exame.matcher(linha);
                if (mExame.matches()) {
                    String descricao = limpar(mExame.group(1));
                    if (pareceExame(descricao)) {
                        exameAtual = descricao;
                        quantidade = mExame.group(2);
                    }
                }
            }
        }
        return atendimentos;
    }

    /**
     * Relatório agrupado por exame e usuário sem a coluna de data. Cada grupo
     * traz o código do exame e a quantidade total; abaixo vêm o paciente e a
     * descrição do exame realizado.
     */
    private static List<Atendimento> extrairSusAgrupadoSemData(PDDocument documento)
            throws IOException {
        List<Atendimento> atendimentos = new ArrayList<>();
        PDFTextStripper extrator = new PDFTextStripper();
        extrator.setSortByPosition(true);

        Pattern comCodigo =
                Pattern.compile("^\\s*(\\d+)\\s*-\\s*([\\p{L}].*?)\\s+(\\d+)\\s*$");
        Pattern semCodigo = Pattern.compile("^\\s*([\\p{L}].*?)\\s+(\\d+)\\s*$");

        String exameAtual = "";
        String codigoExame = "";
        String pacienteAtual = null;
        String codigoPaciente = null;
        String quantidadePaciente = "";

        for (int pagina = 1; pagina <= documento.getNumberOfPages(); pagina++) {
            extrator.setStartPage(pagina);
            extrator.setEndPage(pagina);

            for (String bruta : extrator.getText(documento).split("\\R")) {
                String linha = bruta.replace('\u00A0', ' ');
                if (linha.isBlank()) {
                    continue;
                }

                Matcher mComCodigo = comCodigo.matcher(linha);
                if (mComCodigo.matches()) {
                    String descricao = limpar(mComCodigo.group(2));
                    String codigo = mComCodigo.group(1);
                    if (pareceExame(descricao)) {
                        exameAtual = descricao;
                        codigoExame = codigo;
                        pacienteAtual = null;
                        codigoPaciente = null;
                    } else {
                        pacienteAtual = descricao;
                        codigoPaciente = codigo;
                        quantidadePaciente = mComCodigo.group(3);
                    }
                    continue;
                }

                Matcher mSemCodigo = semCodigo.matcher(linha);
                if (mSemCodigo.matches()) {
                    String descricao = limpar(mSemCodigo.group(1));
                    if (pareceExame(descricao) && pacienteAtual != null
                            && !exameAtual.isEmpty()) {
                        String quantidade = mSemCodigo.group(2).isBlank()
                                ? quantidadePaciente : mSemCodigo.group(2);
                        atendimentos.add(new Atendimento(
                                pacienteAtual, descricao, "SUS", "",
                                codigoPaciente, codigoExame, quantidade, pagina));
                        pacienteAtual = null;
                        codigoPaciente = null;
                        quantidadePaciente = "";
                    }
                }
            }
        }
        return atendimentos;
    }

    private static List<Atendimento> extrairRx(PDDocument documento) throws IOException {
        List<Atendimento> atendimentos = new ArrayList<>();
        SpreadsheetExtractionAlgorithm algoritmoPlanilha = new SpreadsheetExtractionAlgorithm();
        BasicExtractionAlgorithm algoritmoBasico = new BasicExtractionAlgorithm();
        IndicesColunas indices = null;

        try (ObjectExtractor extrator = new ObjectExtractor(documento)) {
            for (int pagina = 1; pagina <= documento.getNumberOfPages(); pagina++) {
                Page paginaPdf = extrator.extract(pagina);
                List<Table> tabelas = algoritmoPlanilha.extract(paginaPdf);
                if (tabelas.isEmpty()) {
                    tabelas = algoritmoBasico.extract(paginaPdf);
                }

                for (Table tabela : tabelas) {
                    for (List<RectangularTextContainer> linha : tabela.getRows()) {
                        List<String> celulas = new ArrayList<>(linha.size());
                        for (RectangularTextContainer celula : linha) {
                            celulas.add(limpar(celula.getText()));
                        }

                        if (ehCabecalho(celulas)) {
                            indices = mapearIndices(celulas);
                            continue;
                        }
                        if (indices == null) {
                            indices = IndicesColunas.PADRAO;
                        }

                        String numero = celula(celulas, indices.numero);
                        if (!numero.matches("\\d+")) {
                            continue;
                        }
                        String paciente = celula(celulas, indices.paciente);
                        String exame = celula(celulas, indices.exame);
                        if (paciente.isBlank() && exame.isBlank()) {
                            continue;
                        }
                        atendimentos.add(new Atendimento(
                                paciente,
                                exame,
                                celula(celulas, indices.convenio),
                                celula(celulas, indices.data),
                                numero,
                                "",
                                celula(celulas, indices.quantidade),
                                pagina));
                    }
                }
            }
        }
        return atendimentos;
    }

    /**
     * Relatório "UNIT Raio-X": tabela com competência, paciente, exame, data,
     * categoria e valor. A primeira coluna do Tabula reúne competência e
     * paciente, por isso é dividida no primeiro espaço.
     */
    private static List<Atendimento> extrairRxUnit(PDDocument documento) throws IOException {
        List<Atendimento> atendimentos = new ArrayList<>();
        Pattern inicioComPaciente = Pattern.compile("^(\\d{2}/\\d{4})\\s+(.+)$");
        Pattern inicioSomenteCompetencia = Pattern.compile("^\\d{2}/\\d{4}$");

        try (ObjectExtractor extrator = new ObjectExtractor(documento)) {
            for (int pagina = 1; pagina <= documento.getNumberOfPages(); pagina++) {
                Page paginaPdf = extrator.extract(pagina);
                List<Table> tabelas = new BasicExtractionAlgorithm().extract(paginaPdf);
                for (Table tabela : tabelas) {
                    for (List<RectangularTextContainer> linha : tabela.getRows()) {
                        List<String> celulas = new ArrayList<>(linha.size());
                        for (RectangularTextContainer celula : linha) {
                            celulas.add(limpar(celula.getText()));
                        }
                        if (celulas.size() < 4) {
                            continue;
                        }

                        String paciente;
                        String exame;
                        String data;
                        String categoria;
                        Matcher mComPaciente = inicioComPaciente.matcher(celulas.get(0));
                        if (mComPaciente.matches()) {
                            paciente = limpar(mComPaciente.group(2));
                            exame = limpar(celulas.get(1));
                            data = limpar(celulas.get(2));
                            categoria = limpar(celulas.get(3));
                        } else if (inicioSomenteCompetencia.matcher(celulas.get(0)).matches()
                                && celulas.size() >= 5) {
                            paciente = limpar(celulas.get(1));
                            exame = limpar(celulas.get(2));
                            data = limpar(celulas.get(3));
                            categoria = limpar(celulas.get(4));
                        } else {
                            continue;
                        }
                        if (paciente.isEmpty() || exame.isEmpty()) {
                            continue;
                        }
                        atendimentos.add(new Atendimento(
                                paciente, exame, categoria, data,
                                "", "", "1", pagina));
                    }
                }
            }
        }
        return atendimentos;
    }

    private static boolean ehCabecalho(List<String> celulas) {
        for (String celula : celulas) {
            String normalizada = NormalizadorNome.normalizar(celula);
            if (normalizada.contains("NOME DO PACIENTE")) {
                return true;
            }
        }
        return false;
    }

    private static IndicesColunas mapearIndices(List<String> celulas) {
        int numero = 0;
        int paciente = 1;
        int exame = 2;
        int data = 3;
        int convenio = 4;
        int quantidade = 7;

        for (int i = 0; i < celulas.size(); i++) {
            String normalizada = NormalizadorNome.normalizar(celulas.get(i));
            if (normalizada.contains("NOME DO PACIENTE") || normalizada.equals("PACIENTE")) {
                paciente = i;
            } else if (normalizada.contains("EXAME")) {
                exame = i;
            } else if (normalizada.contains("DATA")) {
                data = i;
            } else if (normalizada.contains("CONVENIO")) {
                convenio = i;
            } else if (normalizada.contains("QTDADE") || normalizada.contains("QUANTIDADE")) {
                quantidade = i;
            } else if (normalizada.equals("NO") || normalizada.equals("N")
                    || normalizada.contains("NUMERO")) {
                numero = i;
            }
        }
        return new IndicesColunas(numero, paciente, exame, data, convenio, quantidade);
    }

    private static String celula(List<String> celulas, int indice) {
        return indice >= 0 && indice < celulas.size() ? celulas.get(indice) : "";
    }

    private static String limpar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .strip();
    }

    private static boolean pareceExame(String descricao) {
        String normalizada = NormalizadorNome.normalizar(descricao);
        for (String termo : TERMOS_EXAME) {
            if (normalizada.contains(termo)) {
                return true;
            }
        }
        return false;
    }

    static void escrever(Workbook livro, List<Atendimento> atendimentos) {
        Sheet folha = livro.createSheet("Atendimentos");
        String[] colunas = {
                "Paciente", "Exame", "Convenio", "Data",
                "CodigoPaciente", "CodigoExame", "Quantidade", "Pagina"
        };

        CellStyle estiloCabecalho = criarEstiloCabecalho(livro);
        CellStyle estiloCorpo = criarEstiloCorpo(livro);
        Row cabecalho = folha.createRow(0);
        for (int i = 0; i < colunas.length; i++) {
            Cell celula = cabecalho.createCell(i);
            celula.setCellValue(colunas[i]);
            celula.setCellStyle(estiloCabecalho);
        }

        int numeroLinha = 1;
        for (Atendimento atendimento : atendimentos) {
            Row linha = folha.createRow(numeroLinha++);
            linha.createCell(0).setCellValue(atendimento.paciente());
            linha.createCell(1).setCellValue(atendimento.exame());
            linha.createCell(2).setCellValue(atendimento.convenio());
            linha.createCell(3).setCellValue(atendimento.data());
            linha.createCell(4).setCellValue(atendimento.codigoPaciente());
            linha.createCell(5).setCellValue(atendimento.codigoExame());
            linha.createCell(6).setCellValue(atendimento.quantidade());
            linha.createCell(7).setCellValue(atendimento.pagina());
            for (int coluna = 0; coluna < colunas.length; coluna++) {
                linha.getCell(coluna).setCellStyle(estiloCorpo);
            }
        }

        folha.createFreezePane(0, 1);
        for (int coluna = 0; coluna < colunas.length; coluna++) {
            int maior = colunas[coluna].length();
            for (Atendimento atendimento : atendimentos) {
                String valor = switch (coluna) {
                    case 0 -> atendimento.paciente();
                    case 1 -> atendimento.exame();
                    case 2 -> atendimento.convenio();
                    case 3 -> atendimento.data();
                    case 4 -> atendimento.codigoPaciente();
                    case 5 -> atendimento.codigoExame();
                    case 6 -> atendimento.quantidade();
                    default -> String.valueOf(atendimento.pagina());
                };
                maior = Math.max(maior, valor == null ? 0 : valor.length());
            }
            folha.setColumnWidth(coluna, Math.min(60, maior + 2) * 256);
        }
    }

    private static CellStyle criarEstiloCabecalho(Workbook livro) {
        Font fonte = livro.createFont();
        fonte.setBold(true);
        CellStyle estilo = livro.createCellStyle();
        estilo.setFont(fonte);
        estilo.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        EstilosPlanilha.aplicarBordas(estilo);
        return estilo;
    }

    private static CellStyle criarEstiloCorpo(Workbook livro) {
        CellStyle estilo = livro.createCellStyle();
        EstilosPlanilha.aplicarBordas(estilo);
        return estilo;
    }

    private record IndicesColunas(int numero, int paciente, int exame, int data,
                                  int convenio, int quantidade) {
        private static final IndicesColunas PADRAO = new IndicesColunas(0, 1, 2, 3, 4, 7);
    }
}
