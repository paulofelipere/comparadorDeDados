package org.example.relatorio;

/**
 * Seções que podem ser incluídas no relatório exportado.
 */
public enum SecaoRelatorio {
    RESUMO("Resumo"),
    IGUAIS("Nomes iguais"),
    CONFERENCIA("Conferência de exames"),
    CONVENIOS("Convênios"),
    SOMENTE1("Somente no arquivo 1"),
    SOMENTE2("Somente no arquivo 2"),
    SEMELHANTES("Nomes semelhantes"),
    DUPLICADOS("Nomes duplicados"),
    CONSOLIDADO("Consolidado"),
    RESULTADO_FINAL("Resultado final");

    private final String rotulo;

    SecaoRelatorio(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
