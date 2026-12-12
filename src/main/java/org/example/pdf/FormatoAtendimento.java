package org.example.pdf;

/**
 * Formatos de relatório de atendimentos reconhecidos automaticamente.
 */
public enum FormatoAtendimento {
    SUS("SUS"),
    SUS_AGRUPADO("SUS"),
    SUS_AGRUPADO_SEM_DATA("SUS"),
    RX("RX"),
    RX_UNIT("RX");

    private final String rotulo;

    FormatoAtendimento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
