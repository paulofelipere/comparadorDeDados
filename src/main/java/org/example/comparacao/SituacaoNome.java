package org.example.comparacao;

/**
 * Descreve, para a coluna <strong>Situação</strong>, o que difere entre os dois lados
 * de um nome encontrado nos dois arquivos.
 */
public final class SituacaoNome {

    private SituacaoNome() {
    }

    public static String descrever(NomeIgual igual) {
        return descrever(igual, true, true);
    }

    public static String descrever(NomeIgual igual, ResultadoComparacao resultado) {
        return descrever(igual, resultado.examesComparaveis(), resultado.conveniosComparaveis());
    }

    public static String descrever(NomeIgual igual, boolean compararExames,
                                   boolean compararConvenios) {
        if (igual == null) {
            return "";
        }

        boolean grafia = igual.grafiaDiferente();
        boolean exames = igual.examesDiferentes(compararExames);
        boolean convenios = igual.conveniosDiferentes(compararConvenios);

        if (!grafia && !exames && !convenios) {
            return "Idêntico";
        }
        if (grafia && exames && convenios) {
            return "Grafia, exames e convênios diferentes";
        }
        if (grafia && exames) {
            return "Grafia e exames diferentes";
        }
        if (grafia && convenios) {
            return "Grafia e convênios diferentes";
        }
        if (exames && convenios) {
            return "Exames e convênios diferentes";
        }
        if (grafia) {
            return "Grafia diferente";
        }
        if (exames) {
            return "Exames diferentes";
        }
        return "Convênios diferentes";
    }
}
