package org.example.gui;

import org.example.comparacao.ComparacaoMultipla;
import org.example.comparacao.ConsolidadoNomes;
import org.example.comparacao.ResultadoComparacao;
import org.example.modelo.FonteNomes;
import org.example.modelo.TipoArquivo;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Tela inicial do novo fluxo de trabalho: um arquivo-base e dois arquivos
 * comparados individualmente com ele, cada um em sua própria janela.
 *
 * <p>Quando as duas comparações terminam, o botão de consolidado fica
 * disponível e abre uma janela com os três arquivos reunidos.</p>
 */
public final class JanelaBase extends JFrame {

    private static final String TITULO = "Comparador de Dados";
    private static final Color TEXTO_SUAVE = new Color(87, 96, 106);
    private static final Color BORDA = new Color(208, 215, 222);

    private final JTextField campoBase = new JTextField();
    private final JButton botaoBase = new JButton("Escolher arquivo-base...");
    private final JTextField[] campos = {new JTextField(), new JTextField()};
    private final JLabel[] rotulosArquivos = {new JLabel(), new JLabel()};
    private final JButton[] botoesArquivos = {
            new JButton("Escolher e comparar..."),
            new JButton("Escolher e comparar...")
    };
    private final JButton botaoConsolidado =
            new JButton("Abrir consolidado dos três arquivos");
    private final JLabel dicaConsolidado = new JLabel();
    private final JLabel rotuloStatus = new JLabel("Escolha o arquivo-base para começar.");

    private final Path[] arquivos = new Path[2];
    private final ResultadoComparacao[] resultados = new ResultadoComparacao[2];
    private final JanelaComparador[] janelas = new JanelaComparador[2];

    private Path base;
    private Path ultimoDiretorio = Path.of(System.getProperty("user.home"));

    public JanelaBase() {
        super(TITULO);
        JanelaComparador.configurarAparencia();
        configurarBotoes();
        montarInterface();
        setIconImage(JanelaComparador.criarIcone());
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                solicitarSaida();
            }
        });
        setMinimumSize(new Dimension(820, 500));
        setSize(940, 520);
        setLocationRelativeTo(null);
    }

    /**
     * Abre a tela inicial. Os argumentos podem conter o arquivo-base seguido
     * de até dois arquivos a comparar; eles já são abertos nas janelas filhas.
     */
    public static void abrir(String[] argumentos) {
        List<Path> arquivos = new ArrayList<>();
        for (String argumento : argumentos) {
            try {
                Path caminho = Path.of(argumento);
                if (TipoArquivo.detectar(caminho).isPresent()) {
                    arquivos.add(caminho.toAbsolutePath().normalize());
                }
            } catch (InvalidPathException ignored) {
                // Argumento inválido: a interface abre vazia.
            }
        }
        SwingUtilities.invokeLater(() -> {
            JanelaComparador.configurarAparencia();
            JanelaBase janela = new JanelaBase();
            if (!arquivos.isEmpty()) {
                janela.definirBase(arquivos.get(0));
            }
            janela.setVisible(true);
            for (int i = 1; i < Math.min(3, arquivos.size()); i++) {
                janela.iniciarComparacao(i - 1, arquivos.get(i));
            }
        });
    }

    private void configurarBotoes() {
        configurarBotao(botaoBase, 190);
        configurarBotao(botoesArquivos[0], 190);
        configurarBotao(botoesArquivos[1], 190);
        configurarBotao(botaoConsolidado, 260);
    }

    private static void configurarBotao(JButton botao, int largura) {
        Dimension tamanho = botao.getPreferredSize();
        botao.setPreferredSize(new Dimension(largura, tamanho.height));
        botao.setMinimumSize(new Dimension(largura, tamanho.height));
    }

    private void montarInterface() {
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        raiz.add(criarCabecalho(), BorderLayout.NORTH);
        raiz.add(criarCorpo(), BorderLayout.CENTER);
        raiz.add(criarRodape(), BorderLayout.SOUTH);
        setContentPane(raiz);
        setJMenuBar(criarMenu());
        atualizarHabilitacao();
    }

    private JPanel criarCabecalho() {
        JPanel painel = new JPanel();
        painel.setLayout(new BoxLayout(painel, BoxLayout.Y_AXIS));
        painel.setOpaque(false);


        JLabel subtitulo = new JLabel(
                "Escolha o arquivo-base e abra duas comparações independentes com ele.");
        subtitulo.setForeground(TEXTO_SUAVE);
        subtitulo.setAlignmentX(LEFT_ALIGNMENT);

        painel.add(Box.createVerticalStrut(4));
        painel.add(subtitulo);
        return painel;
    }

    private JPanel criarCorpo() {
        JPanel corpo = new JPanel(new GridBagLayout());
        corpo.setOpaque(false);

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.gridx = 0;
        restricoes.weightx = 1;
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        restricoes.anchor = GridBagConstraints.NORTHWEST;

        restricoes.gridy = 0;
        restricoes.insets = new Insets(0, 0, 8, 0);
        corpo.add(criarPainelBase(), restricoes);

        restricoes.gridy = 1;
        corpo.add(criarPainelArquivos(), restricoes);

        restricoes.gridy = 2;
        restricoes.insets = new Insets(0, 0, 0, 0);
        corpo.add(criarPainelConsolidado(), restricoes);

        restricoes.gridy = 3;
        restricoes.weighty = 1;
        restricoes.fill = GridBagConstraints.BOTH;
        corpo.add(Box.createVerticalGlue(), restricoes);
        return corpo;
    }

    private JPanel criarPainelBase() {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(BORDA), "1. Arquivo-base"),
                BorderFactory.createEmptyBorder(4, 6, 6, 6)));

        campoBase.setEditable(false);
        campoBase.setToolTipText("Arquivo de referência usado nas duas comparações.");
        botaoBase.addActionListener(evento -> escolherBase());

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(4, 2, 2, 2);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;

        restricoes.gridy = 0;
        restricoes.gridx = 0;
        restricoes.weightx = 0;
        painel.add(new JLabel("Arquivo-base:"), restricoes);

        restricoes.gridx = 1;
        restricoes.weightx = 1;
        painel.add(campoBase, restricoes);

        restricoes.gridx = 2;
        restricoes.weightx = 0;
        restricoes.fill = GridBagConstraints.NONE;
        painel.add(botaoBase, restricoes);

        JLabel dica = new JLabel(
                "O arquivo-base é a referência. Os outros dois arquivos serão comparados com ele.");
        dica.setForeground(TEXTO_SUAVE);
        dica.setFont(dica.getFont().deriveFont(11f));
        restricoes.gridy = 1;
        restricoes.gridx = 0;
        restricoes.gridwidth = 3;
        restricoes.weightx = 1;
        restricoes.insets = new Insets(2, 2, 0, 2);
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        painel.add(dica, restricoes);
        return painel;
    }

    private JPanel criarPainelArquivos() {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(BORDA),
                        "2. Arquivos para comparar com a base"),
                BorderFactory.createEmptyBorder(4, 6, 6, 6)));

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(4, 2, 2, 2);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;

        for (int i = 0; i < 2; i++) {
            final int indice = i;

            restricoes.gridy = i * 3;
            restricoes.gridx = 0;
            restricoes.weightx = 0;
            painel.add(new JLabel("Arquivo " + (i + 1) + ":"), restricoes);

            campos[i].setEditable(false);
            campos[i].setToolTipText("Arquivo comparado individualmente com o arquivo-base.");
            campos[i].setColumns(32);
            restricoes.gridx = 1;
            restricoes.weightx = 1;
            painel.add(campos[i], restricoes);

            restricoes.gridx = 2;
            restricoes.weightx = 0;
            restricoes.fill = GridBagConstraints.NONE;
            botoesArquivos[i].addActionListener(evento -> escolherArquivo(indice));
            painel.add(botoesArquivos[i], restricoes);

            rotulosArquivos[i].setText("Nenhum arquivo selecionado.");
            rotulosArquivos[i].setForeground(TEXTO_SUAVE);
            rotulosArquivos[i].setFont(rotulosArquivos[i].getFont().deriveFont(11f));
            restricoes.gridy = i * 3 + 1;
            restricoes.gridx = 1;
            restricoes.gridwidth = 2;
            restricoes.weightx = 1;
            restricoes.fill = GridBagConstraints.HORIZONTAL;
            restricoes.insets = new Insets(0, 2, i == 0 ? 8 : 2, 2);
            painel.add(rotulosArquivos[i], restricoes);
            restricoes.gridwidth = 1;
        }
        return painel;
    }

    private JPanel criarPainelConsolidado() {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(BORDA), "3. Consolidado"),
                BorderFactory.createEmptyBorder(4, 6, 6, 6)));

        botaoConsolidado.setToolTipText(
                "Reúne o arquivo-base e os dois arquivos comparados em uma única visão.");
        botaoConsolidado.addActionListener(evento -> abrirConsolidado());

        dicaConsolidado.setForeground(TEXTO_SUAVE);
        dicaConsolidado.setFont(dicaConsolidado.getFont().deriveFont(11f));
        dicaConsolidado.setText("Compare os dois arquivos para liberar o consolidado.");

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.gridx = 0;
        restricoes.weightx = 0;
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.NONE;

        restricoes.gridy = 0;
        restricoes.insets = new Insets(4, 2, 3, 2);
        painel.add(botaoConsolidado, restricoes);

        restricoes.gridy = 1;
        restricoes.weightx = 1;
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        restricoes.insets = new Insets(0, 2, 0, 2);
        painel.add(dicaConsolidado, restricoes);
        return painel;
    }

    private JPanel criarRodape() {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 2));
        rotuloStatus.setForeground(TEXTO_SUAVE);
        painel.add(rotuloStatus, BorderLayout.WEST);
        return painel;
    }

    private JMenuBar criarMenu() {
        JMenuBar barra = new JMenuBar();

        JMenu menuArquivo = new JMenu("Arquivo");
        JMenuItem itemRecomecar = new JMenuItem("Recomeçar...");
        itemRecomecar.addActionListener(evento -> recomecar());
        JMenuItem itemSair = new JMenuItem("Sair");
        itemSair.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q,
                InputEvent.CTRL_DOWN_MASK));
        itemSair.addActionListener(evento -> solicitarSaida());
        menuArquivo.add(itemRecomecar);
        menuArquivo.addSeparator();
        menuArquivo.add(itemSair);

        JMenu menuFerramentas = new JMenu("Ferramentas");
        JMenuItem itemConverterPdf = new JMenuItem("Converter PDF em XLSX...");
        itemConverterPdf.addActionListener(evento ->
                new DialogoConversaoPdf(this).setVisible(true));
        menuFerramentas.add(itemConverterPdf);

        JMenu menuAjuda = new JMenu("Ajuda");
        JMenuItem itemComoFunciona = new JMenuItem("Como funciona");
        itemComoFunciona.addActionListener(evento ->
                new DialogoComoFunciona(this).setVisible(true));
        JMenuItem itemSobre = new JMenuItem("Sobre");
        itemSobre.addActionListener(evento -> JanelaComparador.mostrarSobre(this));
        menuAjuda.add(itemComoFunciona);
        menuAjuda.add(itemSobre);

        barra.add(menuArquivo);
        barra.add(menuFerramentas);
        barra.add(menuAjuda);
        return barra;
    }

    private void escolherBase() {
        Path escolhido = escolherArquivo("Selecionar o arquivo-base");
        if (escolhido != null) {
            definirBase(escolhido);
        }
    }

    private void definirBase(Path novoBase) {
        base = novoBase.toAbsolutePath().normalize();
        campoBase.setText(base.toString());
        ultimoDiretorio = base.getParent();
        for (int i = 0; i < 2; i++) {
            fecharJanela(i);
            arquivos[i] = null;
            resultados[i] = null;
            campos[i].setText("");
            rotulosArquivos[i].setText("Nenhum arquivo selecionado.");
        }
        rotuloStatus.setText("Arquivo-base definido. Escolha os dois arquivos para comparar.");
        atualizarHabilitacao();
    }

    private void escolherArquivo(int indice) {
        if (base == null) {
            aviso("Escolha o arquivo-base primeiro.");
            return;
        }
        Path escolhido = escolherArquivo("Selecionar o arquivo " + (indice + 1));
        if (escolhido != null) {
            iniciarComparacao(indice, escolhido);
        }
    }

    private void iniciarComparacao(int indice, Path arquivo) {
        Path normalizado = arquivo.toAbsolutePath().normalize();
        if (normalizado.equals(base)) {
            aviso("O arquivo de comparação deve ser diferente do arquivo-base.");
            return;
        }
        if (normalizado.equals(arquivos[1 - indice])) {
            aviso("Escolha um arquivo diferente do outro já adicionado.");
            return;
        }

        fecharJanela(indice);
        arquivos[indice] = normalizado;
        resultados[indice] = null;
        campos[indice].setText(normalizado.toString());
        rotulosArquivos[indice].setText("Abrindo comparação...");
        ultimoDiretorio = normalizado.getParent();
        atualizarHabilitacao();

        JanelaComparador janela = new JanelaComparador(base.toString(), normalizado.toString());
        janela.setFecharSemSair(true);
        janela.setAoExibirResultado(resultado -> receberResultado(indice, resultado));
        janelas[indice] = janela;
        janela.setLocationRelativeTo(this);
        var posicao = janela.getLocation();
        janela.setLocation(posicao.x + indice * 36, posicao.y + indice * 36);
        janela.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent evento) {
                if (janelas[indice] == janela) {
                    janelas[indice] = null;
                    if (resultados[indice] == null) {
                        rotulosArquivos[indice].setText(
                                "Janela fechada antes da comparação.");
                    } else {
                        rotulosArquivos[indice].setText(
                                "Janela fechada — último resultado mantido.");
                    }
                }
            }
        });
        janela.setVisible(true);
        janela.compararAutomaticamente();
    }

    private void receberResultado(int indice, ResultadoComparacao resultado) {
        if (resultado == null) {
            return;
        }
        Path baseDaComparacao = resultado.origem1().arquivo().toAbsolutePath().normalize();
        if (base != null && !baseDaComparacao.equals(base)) {
            resultados[indice] = null;
            rotulosArquivos[indice].setText(
                    "A comparação usa outro arquivo-base. Refaça a comparação.");
            atualizarHabilitacao();
            return;
        }

        resultados[indice] = resultado;
        arquivos[indice] = resultado.origem2().arquivo().toAbsolutePath().normalize();
        campos[indice].setText(arquivos[indice].toString());
        rotulosArquivos[indice].setText("Comparado: "
                + resultado.origem2().totalRegistros() + " registro(s) • "
                + (resultado.temDiferencas() ? "com diferenças" : "sem diferenças"));
        atualizarHabilitacao();
    }

    private void atualizarHabilitacao() {
        boolean temBase = base != null;
        for (int i = 0; i < 2; i++) {
            botoesArquivos[i].setEnabled(temBase);
        }
        boolean pronto = resultados[0] != null && resultados[1] != null;
        botaoConsolidado.setEnabled(pronto);
        dicaConsolidado.setText(pronto
                ? "Os três arquivos estão prontos: base + arquivo 1 + arquivo 2."
                : "Compare os dois arquivos para liberar o consolidado.");
    }

    private void abrirConsolidado() {
        if (resultados[0] == null || resultados[1] == null) {
            aviso("Compare os dois arquivos antes de abrir o consolidado.");
            return;
        }
        if (!mesmaOrigem(resultados[0].origem1(), resultados[1].origem1())) {
            aviso("As duas comparações precisam usar o mesmo arquivo-base "
                    + "(mesma aba e mesma coluna).");
            return;
        }

        FonteNomes baseComparada = resultados[0].origem1();
        List<FonteNomes> fontes = List.of(
                baseComparada,
                resultados[0].origem2(),
                resultados[1].origem2());
        ConsolidadoNomes consolidado = ConsolidadoNomes.consolidar(
                fontes.toArray(FonteNomes[]::new));

        List<ResultadoComparacao> comparacoes = List.of(resultados[0], resultados[1]);
        List<String> rotulos = List.of(
                "Base x " + nomeArquivoCurto(resultados[0].origem2()),
                "Base x " + nomeArquivoCurto(resultados[1].origem2()));
        ComparacaoMultipla comparacao = new ComparacaoMultipla(comparacoes, List.of(), rotulos);
        JanelaComparador.abrirConsolidado(consolidado, comparacao, this);
    }

    private void recomecar() {
        int resposta = JOptionPane.showConfirmDialog(this,
                "Recomeçar descarta o arquivo-base, os dois arquivos e as comparações abertas.\n\n"
                        + "Deseja continuar?",
                "Recomeçar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            fecharJanela(i);
            arquivos[i] = null;
            resultados[i] = null;
            campos[i].setText("");
            rotulosArquivos[i].setText("Nenhum arquivo selecionado.");
        }
        base = null;
        campoBase.setText("");
        rotuloStatus.setText("Escolha o arquivo-base para começar.");
        atualizarHabilitacao();
    }

    /** Confirma o encerramento para evitar fechamentos acidentais. */
    private void solicitarSaida() {
        String mensagem = base == null && resultados[0] == null && resultados[1] == null
                ? "Deseja realmente fechar o Comparador de Dados?"
                : """
                Deseja realmente fechar o Comparador de Dados?

                As comparações abertas serão encerradas e os resultados
                que não foram exportados serão perdidos.
                """;
        int resposta = JOptionPane.showOptionDialog(this, mensagem, "Confirmar saída",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null,
                new Object[]{"Sair", "Cancelar"}, "Cancelar");
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            fecharJanela(i);
        }
        dispose();
        System.exit(0);
    }

    private void fecharJanela(int indice) {
        if (janelas[indice] != null) {
            janelas[indice].fechar();
            janelas[indice] = null;
        }
    }

    private Path escolherArquivo(String titulo) {
        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle(titulo);
        if (ultimoDiretorio != null) {
            seletor.setCurrentDirectory(ultimoDiretorio.toFile());
        }
        seletor.setFileFilter(new FileNameExtensionFilter(
                "Arquivos CSV e Excel (*.csv, *.xlsx, *.xls)", "csv", "xlsx", "xls"));
        if (seletor.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File escolhido = seletor.getSelectedFile();
        if (escolhido == null) {
            return null;
        }
        Path caminho = escolhido.toPath().toAbsolutePath().normalize();
        if (TipoArquivo.detectar(caminho).isEmpty()) {
            aviso("Extensão não reconhecida. Escolha um arquivo .csv, .xlsx ou .xls.");
            return null;
        }
        if (!Files.isRegularFile(caminho)) {
            aviso("Arquivo não encontrado:\n" + caminho);
            return null;
        }
        if (caminho.getParent() != null) {
            ultimoDiretorio = caminho.getParent();
        }
        return caminho;
    }

    private static boolean mesmaOrigem(FonteNomes primeiro, FonteNomes segundo) {
        return primeiro != null && segundo != null
                && primeiro.arquivo().toAbsolutePath().normalize()
                        .equals(segundo.arquivo().toAbsolutePath().normalize())
                && Objects.equals(primeiro.aba(), segundo.aba())
                && Objects.equals(primeiro.coluna(), segundo.coluna());
    }

    private static String nomeArquivoCurto(FonteNomes fonte) {
        String nome = fonte.arquivo().getFileName().toString();
        int ponto = nome.lastIndexOf('.');
        return ponto > 0 ? nome.substring(0, ponto) : nome;
    }

    private void aviso(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem,
                "Comparador de Dados", JOptionPane.WARNING_MESSAGE);
    }
}
