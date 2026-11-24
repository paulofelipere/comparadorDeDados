package org.example.pdf;

import java.nio.file.Path;

/**
 * Resultado da conversão de um PDF para XLSX.
 *
 * @param arquivoPdf  PDF de entrada
 * @param arquivoXlsx XLSX gerado
 * @param paginas     quantidade de páginas do PDF
 * @param abas        quantidade de abas (páginas com conteúdo) geradas
 * @param linhas      quantidade total de linhas escritas
 */
public record ResultadoConversao(
        Path arquivoPdf,
        Path arquivoXlsx,
        int paginas,
        int abas,
        int linhas) {
}
