package org.example.comparacao;

import java.awt.Color;

/**
 * Paleta que identifica o arquivo de origem dos exames no Consolidado.
 *
 * <p>A mesma paleta é usada na janela e nos relatórios exportados, para que a
 * cor de cada arquivo seja sempre a mesma.</p>
 */
public final class CoresExames {

    private static final Color[] ORIGENS = {
            new Color(191, 219, 254),
            new Color(187, 247, 208),
            new Color(254, 202, 202),
            new Color(233, 213, 255),
            new Color(253, 230, 138),
            new Color(153, 246, 228)
    };

    private static final Color COMPARTILHADO = new Color(209, 213, 219);

    private CoresExames() {
    }

    /** Cor da origem pelo índice; a lista é cíclica caso existam mais arquivos. */
    public static Color porIndice(int indice) {
        return ORIGENS[Math.floorMod(indice, ORIGENS.length)];
    }

    /** Cor dos exames que aparecem em mais de um arquivo. */
    public static Color compartilhada() {
        return COMPARTILHADO;
    }

    /** Cor do exame conforme as origens em que ele aparece. */
    public static Color doExame(ConsolidadoNomes.Exame exame) {
        if (exame.origens().size() == 1) {
            return porIndice(exame.origens().get(0));
        }
        return COMPARTILHADO;
    }

    /** Preto ou branco, conforme o contraste com a cor de fundo. */
    public static Color doTexto(Color fundo) {
        double luminancia = (0.299 * fundo.getRed()
                + 0.587 * fundo.getGreen()
                + 0.114 * fundo.getBlue()) / 255.0;
        return luminancia > 0.6 ? Color.BLACK : Color.WHITE;
    }

    /** Representação {@code #RRGGBB} usada nos relatórios HTML. */
    public static String hexadecimal(Color cor) {
        return String.format("#%02X%02X%02X", cor.getRed(), cor.getGreen(), cor.getBlue());
    }
}
