package org.example.excel;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import java.util.HashMap;
import java.util.Map;

/**
 * Estilos compartilhados pelas planilhas XLSX geradas pelo programa.
 *
 * <p>Todas as tabelas exportadas usam bordas finas em cada célula, tanto no
 * cabeçalho quanto nos dados, para que o resultado fique legível ao abrir a
 * planilha em qualquer editor.</p>
 */
public final class EstilosPlanilha {

    private static final short COR_BORDA = IndexedColors.GREY_50_PERCENT.getIndex();

    private EstilosPlanilha() {
    }

    /** Aplica borda fina nos quatro lados da célula. */
    public static void aplicarBordas(CellStyle estilo) {
        estilo.setBorderTop(BorderStyle.THIN);
        estilo.setBorderBottom(BorderStyle.THIN);
        estilo.setBorderLeft(BorderStyle.THIN);
        estilo.setBorderRight(BorderStyle.THIN);
        estilo.setTopBorderColor(COR_BORDA);
        estilo.setBottomBorderColor(COR_BORDA);
        estilo.setLeftBorderColor(COR_BORDA);
        estilo.setRightBorderColor(COR_BORDA);
    }

    /** Cria um estilo de corpo de tabela já com bordas. */
    public static CellStyle corpoComBordas(Workbook livro) {
        CellStyle estilo = livro.createCellStyle();
        aplicarBordas(estilo);
        return estilo;
    }

    /**
     * Garante bordas em todas as células das tabelas de um livro.
     *
     * <p>Cada bloco contíguo de linhas preenchidas cuja primeira linha tenha
     * mais de uma coluna é tratado como uma tabela: o cabeçalho e as linhas de
     * dados recebem bordas, incluindo células vazias dentro do intervalo e
     * células pertencentes a regiões mescladas.</p>
     */
    public static void aplicarBordasNasTabelas(Workbook livro) {
        CellStyle corpo = corpoComBordas(livro);
        Map<Short, CellStyle> cache = new HashMap<>();
        for (int indice = 0; indice < livro.getNumberOfSheets(); indice++) {
            aplicarNaAba(livro, livro.getSheetAt(indice), corpo, cache);
        }
    }

    private static void aplicarNaAba(Workbook livro, Sheet aba, CellStyle corpo,
                                     Map<Short, CellStyle> cache) {
        int ultimaLinha = aba.getLastRowNum();
        int numeroLinha = 0;
        while (numeroLinha <= ultimaLinha) {
            Row primeira = aba.getRow(numeroLinha);
            if (primeira == null || primeira.getLastCellNum() <= 1) {
                numeroLinha++;
                continue;
            }
            int colunas = primeira.getLastCellNum();
            int fim = numeroLinha;
            while (fim + 1 <= ultimaLinha && linhaPreenchida(aba.getRow(fim + 1))) {
                fim++;
            }
            for (int linha = numeroLinha; linha <= fim; linha++) {
                Row atual = aba.getRow(linha);
                if (atual == null) {
                    atual = aba.createRow(linha);
                }
                for (int coluna = 0; coluna < colunas; coluna++) {
                    Cell celula = atual.getCell(coluna);
                    if (celula == null) {
                        celula = atual.createCell(coluna);
                        celula.setCellStyle(corpo);
                    } else {
                        celula.setCellStyle(comBordas(livro, celula.getCellStyle(), cache));
                    }
                }
            }
            numeroLinha = fim + 1;
        }
    }

    private static boolean linhaPreenchida(Row linha) {
        return linha != null && linha.getLastCellNum() > 0;
    }

    private static CellStyle comBordas(Workbook livro, CellStyle original,
                                       Map<Short, CellStyle> cache) {
        return cache.computeIfAbsent(original.getIndex(), indice -> {
            CellStyle copia = livro.createCellStyle();
            copia.cloneStyleFrom(original);
            aplicarBordas(copia);
            return copia;
        });
    }
}
