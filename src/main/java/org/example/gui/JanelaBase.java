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
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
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

    private static final String TITULO = "Comparador de Dados — Arquivo-base";
    private static final Color TEXTO_SUAVE = new Color(87, 96, 106);
    private static final Color BORDA = new Color(208, 215, 222);

    private final JTextField campoBase = new JTextField();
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
        montarInterface();
        setIconImage(JanelaComparador.criarIcone());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 560));
        setSize(940, 620);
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

    private void montarInterface() {
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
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

        JLabel titulo = new JLabel("Comparador de Dados");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitulo = new JLabel(
                "Escolha o arquivo-base e abra duas comparações independentes com ele.");
        subtitulo.setForeground(TEXTO_SUAVE);
        subtitulo.setAlignmentX(LEFT_ALIGNMENT);

        painel.add(titulo);
        painel.add(Box.createVerticalStrut(4));
        painel.add(subtitulo);
        return painel;
    }

    private JPanel criarCorpo() {
        JPanel corpo = new JPanel();
        corpo.setLayout(new BoxLayout(corpo, BoxLayout.Y_AXIS));
        corpo.setOpaque(false);
        corpo.add(criarPainelBase());
        corpo.add(Box.createVerticalStrut(10));
        corpo.add(criarPainelArquivos());
        corpo.add(Box.createVerticalStrut(10));
        corpo.add(criarPainelConsolidado());
        corpo.add(Box.createVerticalGlue());
        return corpo;
    }

    private JPanel criarPainelBase() {
        JPanel painel = new JPanel(new BorderLayout(0, 5));
        painel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDA), "1. Arquivo-base"));

        campoBase.setEditable(false);
        campoBase.setToolTipText("Arquivo de referência usado nas duas comparações.");
        JButton escolher = new JButton("Escolher arquivo-base...");
        escolher.addActionListener(evento -> escolherBase());

        JPanel linha = new JPanel(new BorderLayout(8, 0));
        linha.add(new JLabel("Arquivo-base:"), BorderLayout.WEST);
        linha.add(campoBase, BorderLayout.CENTER);
        linha.add(escolher, BorderLayout.EAST);
        painel.add(linha, BorderLayout.CENTER);

        JLabel dica = new JLabel(
                "O arquivo-base é a referência. Os outros dois arquivos serão comparados com ele.");
        dica.setForeground(TEXTO_SUAVE);
        dica.setFont(dica.getFont().deriveFont(11f));
        painel.add(dica, BorderLayout.SOUTH);
        return painel;
    }

    private JPanel criarPainelArquivos() {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDA), "2. Arquivos para comparar com a base"));

        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(4, 4, 4, 4);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;
        restricoes.weightx = 1;

        for (int i = 0; i < 2; i++) {
            final int indice = i;

            restricoes.gridy = i * 2;
            restricoes.gridx = 0;
            restricoes.weightx = 0;
            painel.add(new JLabel("Arquivo " + (i + 1) + ":"), restricoes);

            campos[i].setEditable(false);
            campos[i].setToolTipText("Arquivo comparado individualmente com o arquivo-base.");
            campos[i].setColumns(40);
            restricoes.gridx = 1;
            restricoes.weightx = 1;
            painel.add(campos[i], restricoes);

            restricoes.gridx = 2;
            restricoes.weightx = 0;
            botoesArquivos[i].addActionListener(evento -> escolherArquivo(indice));
            painel.add(botoesArquivos[i], restricoes);

            rotulosArquivos[i].setText("Nenhum arquivo selecionado.");
            rotulosArquivos[i].setForeground(TEXTO_SUAVE);
            rotulosArquivos[i].setFont(rotulosArquivos[i].getFont().deriveFont(11f));
            restricoes.gridy = i * 2 + 1;
            restricoes.gridx = 1;
            restricoes.gridwidth = 2;
            painel.add(rotulosArquivos[i], restricoes);
            restricoes.gridwidth = 1;
        }
        return painel;
    }

    private JPanel criarPainelConsolidado() {
        JPanel painel = new JPanel(new BorderLayout(8, 4));
        painel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDA), "3. Consolidado"));

        botaoConsolidado.setFont(botaoConsolidado.getFont().deriveFont(Font.BOLD));
        botaoConsolidado.setToolTipText(
                "Reúne o arquivo-base e os dois arquivos comparados em uma única visão.");
        botaoConsolidado.addActionListener(evento -> abrirConsolidado());

        dicaConsolidado.setForeground(TEXTO_SUAVE);
        dicaConsolidado.setText("Compare os dois arquivos para liberar o consolidado.");

        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        esquerda.setOpaque(false);
        esquerda.add(botaoConsolidado);

        painel.add(esquerda, BorderLayout.NORTH);
        painel.add(dicaConsolidado, BorderLayout.SOUTH);
        return painel;
    }

    private JPanel criarRodape() {
        JPanel painel = new JPanel(new BorderLayout());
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
        itemSair.addActionListener(evento -> {
            dispose();
            System.exit(0);
        });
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
        menuAjuda.add(itemComoFunciona);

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
