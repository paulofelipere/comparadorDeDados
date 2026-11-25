package org.example.relatorio;

/**
 * Seções que podem ser incluídas no relatório exportado.
 */
public enum SecaoRelatorio {
    RESUMO("Resumo"),
    IGUAIS("Iguais"),
    CONFERENCIA("Conferência de exames"),
    SOMENTE1("Somente no arquivo 1"),
    SOMENTE2("Somente no arquivo 2"),
    SEMELHANTES("Semelhantes"),
    DUPLICADOS("Duplicados"),
    CONSOLIDADO("Consolidado");

    private final String rotulo;

    SecaoRelatorio(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
