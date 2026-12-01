package org.example.gui;

import org.example.relatorio.SecaoRelatorio;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Janela para escolher qual comparação e quais seções serão exportadas.
 */
public final class DialogoExportarRelatorio extends JDialog {

    private static final Color TEXTO_SUAVE = new Color(87, 96, 106);

    private final Map<SecaoRelatorio, JCheckBox> caixas = new EnumMap<>(SecaoRelatorio.class);
    private final JComboBox<OpcaoComparacao> comboComparacao = new JComboBox<>();
    private final List<OpcaoComparacao> comparacoes;
    private final int indiceInicial;
    private JPanel lista;
    private EscolhaExportacao escolha;

    private DialogoExportarRelatorio(Window dono, List<OpcaoComparacao> comparacoes,
                                     int indiceInicial) {
        super(dono, "Exportar relatório", ModalityType.APPLICATION_MODAL);
        this.comparacoes = comparacoes == null || comparacoes.isEmpty()
                ? List.of(new OpcaoComparacao("Comparação atual", Map.of(), false, false, false))
                : List.copyOf(comparacoes);
        this.indiceInicial = indiceInicial;
        montarInterface();
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(520, 520);
        setMinimumSize(new Dimension(460, 480));
        setLocationRelativeTo(dono);
    }

    /**
     * Mostra a janela e devolve a comparação e as seções escolhidas, ou {@code null}
     * se o usuário cancelar.
     */
    public static EscolhaExportacao escolher(Window dono, List<OpcaoComparacao> comparacoes,
                                             int indiceInicial) {
        DialogoExportarRelatorio dialogo =
                new DialogoExportarRelatorio(dono, comparacoes, indiceInicial);
        dialogo.setVisible(true);
        return dialogo.escolha;
    }

    private void montarInterface() {
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));

        JLabel titulo = new JLabel("Exportar relatório");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 15f));
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel explicacao = new JLabel(
                "<html><body style=\"width: 460px\">"
                        + "Escolha a comparação e as abas que serão incluídas no arquivo."
                        + "<br>O formato XLSX gera uma planilha para cada aba.</body></html>");
        explicacao.setForeground(TEXTO_SUAVE);
        explicacao.setAlignmentX(Component.LEFT_ALIGNMENT);

        for (OpcaoComparacao comparacao : comparacoes) {
            comboComparacao.addItem(comparacao);
        }
        int selecionado = Math.max(0, Math.min(indiceInicial, comparacoes.size() - 1));
        comboComparacao.setSelectedIndex(selecionado);
        comboComparacao.setEnabled(comparacoes.size() > 1);
        comboComparacao.setMaximumRowCount(12);
        comboComparacao.setToolTipText(comparacoes.size() > 1
                ? "Escolha qual comparação será usada no relatório."
                : "Há apenas uma comparação disponível.");
        comboComparacao.addActionListener(evento -> atualizarRotulos());

        JPanel linhaComparacao = new JPanel(new BorderLayout(8, 0));
        linhaComparacao.add(new JLabel("Comparação:"), BorderLayout.WEST);
        linhaComparacao.add(comboComparacao, BorderLayout.CENTER);
        linhaComparacao.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel cabecalho = new JPanel();
        cabecalho.setLayout(new BoxLayout(cabecalho, BoxLayout.Y_AXIS));
        cabecalho.add(titulo);
        cabecalho.add(Box.createVerticalStrut(4));
        cabecalho.add(explicacao);
        cabecalho.add(Box.createVerticalStrut(12));
        cabecalho.add(linhaComparacao);
        raiz.add(cabecalho, BorderLayout.NORTH);

        lista = new JPanel();
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        lista.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(208, 215, 222)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        for (SecaoRelatorio secao : SecaoRelatorio.values()) {
            JCheckBox caixa = new JCheckBox(secao.rotulo(), true);
            caixas.put(secao, caixa);
            caixa.setAlignmentX(LEFT_ALIGNMENT);
            lista.add(caixa);
        }
        raiz.add(lista, BorderLayout.CENTER);

        JButton marcarTodos = new JButton("Marcar todos");
        marcarTodos.addActionListener(evento -> marcar(true));
        JButton desmarcarTodos = new JButton("Desmarcar todos");
        desmarcarTodos.addActionListener(evento -> marcar(false));

        JPanel atalhos = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        atalhos.add(marcarTodos);
        atalhos.add(desmarcarTodos);

        JButton exportar = new JButton("Exportar");
        exportar.setFont(exportar.getFont().deriveFont(Font.BOLD));
        exportar.addActionListener(evento -> confirmar());
        getRootPane().setDefaultButton(exportar);

        JButton cancelar = new JButton("Cancelar");
        cancelar.addActionListener(evento -> {
            escolha = null;
            dispose();
        });

        JPanel rodape = new JPanel(new BorderLayout(0, 8));
        rodape.add(atalhos, BorderLayout.NORTH);
        JPanel linhaBotoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        linhaBotoes.add(exportar);
        linhaBotoes.add(cancelar);
        rodape.add(linhaBotoes, BorderLayout.SOUTH);
        raiz.add(rodape, BorderLayout.SOUTH);

        add(raiz);
        atualizarRotulos();
    }

    private void atualizarRotulos() {
        OpcaoComparacao opcao = (OpcaoComparacao) comboComparacao.getSelectedItem();
        if (opcao == null) {
            return;
        }
        for (Map.Entry<SecaoRelatorio, JCheckBox> entrada : caixas.entrySet()) {
            SecaoRelatorio secao = entrada.getKey();
            JCheckBox caixa = entrada.getValue();
            caixa.setText(opcao.rotulosSecoes().getOrDefault(secao, secao.rotulo()));
            boolean disponivel = secao != SecaoRelatorio.CONSOLIDADO
                    || opcao.consolidadoDisponivel();
            if (secao == SecaoRelatorio.CONVENIOS) {
                disponivel = opcao.conveniosDisponivel();
            }
            if (secao == SecaoRelatorio.RESULTADO_FINAL) {
                disponivel = opcao.resultadoFinalDisponivel();
            }
            boolean estavaOculto = !caixa.isVisible();
            caixa.setVisible(disponivel);
            caixa.setEnabled(disponivel);
            if (!disponivel) {
                caixa.setSelected(false);
            } else if (estavaOculto) {
                caixa.setSelected(true);
            }
        }
        lista.revalidate();
        lista.repaint();
    }

    private void marcar(boolean selecionado) {
        for (JCheckBox caixa : caixas.values()) {
            if (caixa.isVisible()) {
                caixa.setSelected(selecionado);
            }
        }
    }

    private void confirmar() {
        Set<SecaoRelatorio> escolhidas = EnumSet.noneOf(SecaoRelatorio.class);
        for (Map.Entry<SecaoRelatorio, JCheckBox> entrada : caixas.entrySet()) {
            JCheckBox caixa = entrada.getValue();
            if (caixa.isVisible() && caixa.isSelected()) {
                escolhidas.add(entrada.getKey());
            }
        }
        if (escolhidas.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecione pelo menos uma aba para exportar.",
                    "Exportar relatório", JOptionPane.WARNING_MESSAGE);
            return;
        }
        escolha = new EscolhaExportacao(comboComparacao.getSelectedIndex(), escolhidas);
        dispose();
    }

    /** Opção de comparação exibida no seletor da janela. */
    public record OpcaoComparacao(String rotulo, Map<SecaoRelatorio, String> rotulosSecoes,
                                  boolean consolidadoDisponivel,
                                  boolean conveniosDisponivel,
                                  boolean resultadoFinalDisponivel) {

        public OpcaoComparacao {
            rotulosSecoes = Map.copyOf(rotulosSecoes);
        }

        @Override
        public String toString() {
            return rotulo;
        }
    }

    /** Comparação e seções escolhidas para a exportação. */
    public record EscolhaExportacao(int comparacao, Set<SecaoRelatorio> secoes) {
    }
}
