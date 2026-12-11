package org.example.gui;

import org.example.comparacao.ComparacaoMultipla;
import org.example.comparacao.ComparacaoAcumulada;
import org.example.comparacao.ComparadorNomes;
import org.example.comparacao.ConferenciaExame;
import org.example.comparacao.ConferenciaExames;
import org.example.comparacao.ConsolidadoNomes;
import org.example.comparacao.ConvenioPaciente;
import org.example.comparacao.CoresExames;
import org.example.comparacao.Datas;
import org.example.comparacao.Duplicado;
import org.example.comparacao.NomeIgual;
import org.example.comparacao.ParSemelhante;
import org.example.comparacao.ResultadoComparacao;
import org.example.comparacao.SituacaoNome;
import org.example.excecao.LeituraException;
import org.example.leitor.DetectorColuna;
import org.example.leitor.LeitorCsv;
import org.example.leitor.LeitorXlsx;
import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;
import org.example.modelo.TipoArquivo;
import org.example.relatorio.ExportadorRelatorio;
import org.example.relatorio.SecaoRelatorio;
import org.example.servico.ParametrosComparacao;
import org.example.servico.ServicoComparacao;

import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.Scrollable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Janela principal da interface gráfica do comparador de nomes.
 *
 * <p>Os dois arquivos podem ser CSV, XLSX ou uma combinação dos dois tipos.</p>
 */
public final class JanelaComparador extends JFrame {

    private static final String TITULO = "Comparador de Dados";

    /**
     * Link do perfil no LinkedIn. Pode ser sobrescrito na execução com
     * {@code -Dlinkedin.url=https://...}.
     */
    private static final String LINKEDIN_URL = System.getProperty("linkedin.url",
            "https://www.linkedin.com/in/paulofeliperezende/");

    /**
     * Link do perfil no GitHub. Pode ser sobrescrito na execução com
     * {@code -Dgithub.url=https://...}.
     */
    private static final String GITHUB_URL = System.getProperty("github.url",
            "https://github.com/paulofelipere");
    private static final Color TEXTO_SUAVE = new Color(87, 96, 106);
    private static final Color BORDA = new Color(208, 215, 222);
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final String[] TIPOS = {"Automático", "CSV", "XLSX"};
    private static final String PRIMEIRA_ABA = "Primeira aba";

    /** Ícone 0x0 para remover o recuo de check/ícone dos itens de menu. */
    private static final Icon ICONE_VAZIO = new Icon() {
        @Override
        public void paintIcon(Component componente, Graphics desenho, int x, int y) {
        }

        @Override
        public int getIconWidth() {
            return 0;
        }

        @Override
        public int getIconHeight() {
            return 0;
        }
    };

    private final JTextField campoArquivo1 = new JTextField();
    private final JTextField campoArquivo2 = new JTextField();
    private final JComboBox<String> tipoArquivo1 = new JComboBox<>(TIPOS);
    private final JComboBox<String> tipoArquivo2 = new JComboBox<>(TIPOS);
    private final JTextField campoColuna1 = new JTextField();
    private final JTextField campoColuna2 = new JTextField();
    private final SeletorAba seletorAba1 = new SeletorAba("Aba 1:");
    private final SeletorAba seletorAba2 = new SeletorAba("Aba 2:");
    private final JComboBox<String> comboDelimitador = new JComboBox<>(new String[]{
            "Automático", "Ponto e vírgula (;)", "Vírgula (,)", "Tabulação", "Barra vertical (|)"});
    private final JComboBox<String> comboCodificacao = new JComboBox<>(new String[]{
            "Automático", "UTF-8", "Windows-1252", "ISO-8859-1"});
    private final JSpinner spinnerLimiar = new JSpinner(new SpinnerNumberModel(0.88, 0.50, 1.00, 0.01));
    private final JSpinner spinnerLimiarExames = new JSpinner(new SpinnerNumberModel(80, 50, 100, 5));
    private final JCheckBox checkSimilaridade = new JCheckBox("Procurar nomes parecidos", true);
    private final JCheckBox checkTodasAbas = new JCheckBox("Comparar todas as abas (XLSX)");
    private final JCheckBox checkSemCabecalho1 = new JCheckBox("Arquivo 1 sem cabeçalho");
    private final JCheckBox checkSemCabecalho2 = new JCheckBox("Arquivo 2 sem cabeçalho");

    private final JButton botaoComparar = new JButton("Comparar");
    private final JButton botaoExportar = new JButton("Exportar relatório...");
    private final JButton botaoAdicionar = new JButton("Adicionar arquivo...");
    private final JButton botaoCongelar = new JButton("Congelar resultado");
    private final JButton botaoCompararCongelado = new JButton("Escolher novo arquivo...");
    private final JButton botaoDescongelar = new JButton("Descongelar");
    private final JButton botaoRemoverComparacao = new JButton("Remover comparação");
    private final JLabel rotuloCongelado = new JLabel();
    private final JPanel painelCongelado = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
    private final JButton botaoCompararNovo = new JButton("Comparar");
    private final JTextField campoNovoArquivo = new JTextField();
    private final JComboBox<String> comboAbaNovo = new JComboBox<>();
    private final JPanel painelNovoArquivo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
    private Path novoArquivoSelecionado;
    private TipoArquivo tipoNovoArquivo;
    private final JButton botaoRemoverAdicional = new JButton("Remover");
    private final JToggleButton botaoOpcoesAvancadas = new JToggleButton("Opções avançadas");
    private final JButton botaoPadroes = new JButton("Restaurar padrões");

    private final DefaultListModel<String> modeloAdicionais = new DefaultListModel<>();
    private final JList<String> listaAdicionais = new JList<>(modeloAdicionais);
    private final JPanel painelAdicionais = new JPanel(new BorderLayout(6, 4));
    private JPanel painelOpcoes;

    private final JLabel rotuloDetalhes = new JLabel("As colunas de nomes são detectadas automaticamente.");
    private final JLabel rotuloStatus = new JLabel("Pronto.");
    private final JProgressBar progresso = new JProgressBar();
    private final JTabbedPane abas = new JTabbedPane();
    private final JComboBox<String> comboAbasResultado = new JComboBox<>();
    private final JButton botaoAbaAnterior = new JButton("<");
    private final JButton botaoAbaProximo = new JButton(">");
    private final JPanel painelSeletorAba = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final Map<Component, JTextField> filtrosPorPainel = new LinkedHashMap<>();

    private JMenuItem menuExportar;
    private JPanel painelSuperior;
    private JPanel painelResultado;
    private JPanel painelFormulario;
    private ConsolidadoNomes consolidadoExibido;
    private Consumer<ResultadoComparacao> aoExibirResultado;
    private boolean fecharSemSair;
    private ComparacaoMultipla comparacaoAtual;
    private ResultadoComparacao resultadoAtual;
    private FonteNomes baseCongelada;
    private List<ResultadoComparacao> resultadosCongelados = new ArrayList<>();
    private List<String> rotulosCongelados = new ArrayList<>();
    private List<String> avisosCongelados = new ArrayList<>();
    private boolean exibindoCongelado;
    private Path ultimoDiretorio;
    private boolean atualizandoSeletor;
    private SwingWorker<ComparacaoMultipla, Void> trabalhoAtual;

    public JanelaComparador(String arquivo1Inicial, String arquivo2Inicial) {
        super(TITULO);
        configurarAparencia();
        this.ultimoDiretorio = diretorioInicial();
        montarInterface();
        preencherArquivoInicial(campoArquivo1, tipoArquivo1, arquivo1Inicial);
        preencherArquivoInicial(campoArquivo2, tipoArquivo2, arquivo2Inicial);
        atualizarSeletorAba1();
        atualizarSeletorAba2();
        setIconImage(criarIcone());
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                solicitarSaida();
            }
        });
        Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int largura = Math.min(1120, Math.max(920, area.width - 40));
        int altura = Math.min(780, Math.max(660, area.height - 40));
        setMinimumSize(new Dimension(Math.min(920, largura), Math.min(660, altura)));
        setSize(largura, altura);
        setLocationRelativeTo(null);
    }

    /**
     * Abre a janela na thread de interface do Swing.
     * Os argumentos podem conter caminhos de arquivos para já preencher os campos.
     */
    public static void abrir(String[] argumentos) {
        List<String> arquivos = new ArrayList<>();
        for (String argumento : argumentos) {
            String minusculo = argumento.toLowerCase(Locale.ROOT);
            if (minusculo.endsWith(".csv") || minusculo.endsWith(".xlsx") || minusculo.endsWith(".xls")) {
                arquivos.add(argumento);
            }
        }
        String arquivo1 = arquivos.isEmpty() ? null : arquivos.get(0);
        String arquivo2 = arquivos.size() < 2 ? null : arquivos.get(1);
        SwingUtilities.invokeLater(() -> {
            configurarAparencia();
            new JanelaComparador(arquivo1, arquivo2).setVisible(true);
        });
    }

    /** Abre uma janela somente com o consolidado já calculado. */
    public static void abrirConsolidado(ConsolidadoNomes consolidado,
                                        ComparacaoMultipla comparacoes,
                                        Window dono) {
        SwingUtilities.invokeLater(() -> {
            configurarAparencia();
            JanelaComparador janela = new JanelaComparador(null, null);
            janela.configurarModoConsolidado(consolidado, comparacoes);
            janela.setLocationRelativeTo(dono);
            janela.setVisible(true);
        });
    }

    /** Executa a comparação assim que a janela estiver visível. */
    public void compararAutomaticamente() {
        SwingUtilities.invokeLater(this::comparar);
    }

    /** Avisa quando um resultado passa a ser exibido (inclusive ao trocar de aba). */
    public void setAoExibirResultado(Consumer<ResultadoComparacao> ouvinte) {
        this.aoExibirResultado = ouvinte;
    }

    /** Faz a janela ser fechada sem encerrar o programa (usado pelas janelas filhas). */
    public void setFecharSemSair(boolean fecharSemSair) {
        this.fecharSemSair = fecharSemSair;
    }

    /** Fecha esta janela, cancelando uma comparação em andamento. */
    public void fechar() {
        if (trabalhoAtual != null) {
            trabalhoAtual.cancel(true);
            trabalhoAtual = null;
        }
        dispose();
    }

    private void configurarModoConsolidado(ConsolidadoNomes consolidado,
                                           ComparacaoMultipla comparacoes) {
        this.consolidadoExibido = consolidado;
        this.comparacaoAtual = comparacoes;
        setFecharSemSair(true);
        if (painelSuperior != null) {
            painelSuperior.setVisible(false);
        }
        botaoComparar.setVisible(false);
        botaoAdicionar.setVisible(false);
        botaoCongelar.setVisible(false);
        botaoOpcoesAvancadas.setVisible(false);
        botaoExportar.setVisible(true);
        botaoExportar.setText("Exportar consolidado...");
        botaoExportar.setEnabled(true);
        getRootPane().setDefaultButton(botaoExportar);

        abas.removeAll();
        adicionarAbaConsolidado(consolidado);
        abas.setSelectedIndex(0);
        ocultarCabecalhoDasAbas();

        if (painelResultado != null) {
            painelResultado.removeAll();
            painelResultado.add(criarCabecalhoConsolidado(consolidado), BorderLayout.NORTH);
            painelResultado.add(abas, BorderLayout.CENTER);
            painelResultado.revalidate();
            painelResultado.repaint();
        }

        rotuloDetalhes.setText("Consolidado dos três arquivos: "
                + consolidado.linhas().size() + " paciente(s).");
        rotuloStatus.setText("Consolidado gerado a partir do arquivo-base e dos dois arquivos comparados.");
        setTitle("Consolidado — " + TITULO);
        setMinimumSize(new Dimension(900, 600));
        setJMenuBar(null);
    }

    private JPanel criarCabecalhoConsolidado(ConsolidadoNomes consolidado) {
        JPanel barra = new JPanel(new BorderLayout(12, 0));
        barra.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);

        JLabel titulo = new JLabel("Consolidado dos três arquivos");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 17f));

        JLabel subtitulo = new JLabel(consolidado.linhas().size() + " paciente(s) • "
                + String.join(" + ", consolidado.nomesOrigens()));
        subtitulo.setForeground(TEXTO_SUAVE);
        subtitulo.setFont(subtitulo.getFont().deriveFont(11f));
        subtitulo.setToolTipText(String.join("\n", consolidado.nomesOrigens()));

        textos.add(titulo);
        textos.add(Box.createVerticalStrut(2));
        textos.add(subtitulo);

        barra.add(textos, BorderLayout.WEST);
        barra.add(botaoExportar, BorderLayout.EAST);
        return barra;
    }

    /** Remove a faixa de abas; a janela do consolidado tem apenas um conteúdo. */
    private void ocultarCabecalhoDasAbas() {
        abas.setUI(new BasicTabbedPaneUI() {
            @Override
            protected int calculateTabAreaHeight(int tabPlacement, int horizRunCount,
                                                 int maxTabHeight) {
                return 0;
            }
        });
        abas.setBorder(null);
    }

    static void configurarAparencia() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Mantém o visual padrão do Java se o sistema não fornecer um Look and Feel.
        }
        UIManager.put("Table.showGrid", Boolean.TRUE);
        UIManager.put("Button.disabledText", new Color(120, 120, 120));
        UIManager.put("Button.disabledForeground", new Color(120, 120, 120));
        // Remove o recuo reservado para ícones de check nos menus (Windows LAF).
        UIManager.put("MenuItem.minimumTextOffset", 0);
        UIManager.put("Menu.minimumTextOffset", 0);
        UIManager.put("MenuItem.afterCheckIconGap", 0);
        UIManager.put("Menu.afterCheckIconGap", 0);
        UIManager.put("MenuItem.checkIcon", ICONE_VAZIO);
        UIManager.put("Menu.checkIcon", ICONE_VAZIO);
    }

    private static Path diretorioInicial() {
        Path dados = Path.of("dados");
        if (Files.isDirectory(dados)) {
            return dados.toAbsolutePath();
        }
        return Path.of(System.getProperty("user.home"));
    }

    static Image criarIcone() {
        int tamanho = 64;
        BufferedImage imagem = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
        Graphics2D desenho = imagem.createGraphics();
        desenho.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        desenho.setColor(new Color(24, 74, 122));
        desenho.fillRoundRect(2, 2, tamanho - 4, tamanho - 4, 16, 16);
        desenho.setColor(Color.WHITE);
        desenho.setFont(new Font("Segoe UI", Font.BOLD, 26));
        FontMetrics medidas = desenho.getFontMetrics();
        String texto = "CD";
        int x = (tamanho - medidas.stringWidth(texto)) / 2;
        int y = (tamanho - medidas.getHeight()) / 2 + medidas.getAscent() - 2;
        desenho.drawString(texto, x, y);
        desenho.setColor(new Color(72, 187, 120));
        desenho.fillRoundRect(18, 48, 28, 4, 2, 2);
        desenho.dispose();
        return imagem;
    }

    private void montarInterface() {
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
        painelSuperior = criarPainelSuperior();
        painelResultado = criarPainelResultado();
        raiz.add(painelSuperior, BorderLayout.NORTH);
        raiz.add(painelResultado, BorderLayout.CENTER);
        raiz.add(criarBarraStatus(), BorderLayout.SOUTH);
        setContentPane(raiz);
        setJMenuBar(criarMenu());
        getRootPane().setDefaultButton(botaoComparar);
        getRootPane().registerKeyboardAction(evento -> focarFiltroAtual(),
                KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        botaoComparar.addActionListener(evento -> comparar());
        botaoExportar.addActionListener(evento -> exportarRelatorio());
        botaoExportar.setEnabled(false);
        botaoAdicionar.addActionListener(evento -> adicionarArquivos());
        botaoCongelar.setEnabled(false);
        botaoCongelar.setToolTipText("Congela a união dos registros comparados para servir de base "
                + "aos próximos arquivos.");
        botaoCongelar.addActionListener(evento -> congelarResultado());
        botaoCompararCongelado.setToolTipText("Escolhe o novo arquivo; depois selecione a aba "
                + "e clique em Comparar.");
        botaoCompararCongelado.addActionListener(evento -> escolherNovoArquivoCongelado());
        botaoCompararNovo.setEnabled(false);
        botaoCompararNovo.setToolTipText("Compara o novo arquivo selecionado com o resultado congelado.");
        botaoCompararNovo.addActionListener(evento -> compararNovoComCongelado());
        botaoDescongelar.setToolTipText("Descarta a base congelada.");
        botaoDescongelar.addActionListener(evento -> descongelar());
        botaoRemoverComparacao.setEnabled(false);
        botaoRemoverComparacao.setToolTipText(
                "Remove a comparação selecionada da lista. A base congelada não é alterada.");
        botaoRemoverComparacao.addActionListener(evento -> removerComparacaoAtual());
        botaoRemoverAdicional.setEnabled(false);
        botaoRemoverAdicional.addActionListener(evento -> removerAdicionalSelecionado());
        listaAdicionais.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaAdicionais.addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                botaoRemoverAdicional.setEnabled(listaAdicionais.getSelectedIndex() >= 0);
            }
        });
        botaoOpcoesAvancadas.setToolTipText("Mostrar ou ocultar colunas, limiar, formato e cabeçalho.");
        botaoOpcoesAvancadas.addActionListener(evento -> {
            boolean mostrar = botaoOpcoesAvancadas.isSelected();
            painelOpcoes.setVisible(mostrar);
            botaoOpcoesAvancadas.setText(mostrar ? "Ocultar opções" : "Opções avançadas");
            if (painelOpcoes.getParent() != null) {
                painelOpcoes.getParent().revalidate();
                painelOpcoes.getParent().repaint();
            }
        });
        botaoPadroes.addActionListener(evento -> restaurarPadroes());
        botaoPadroes.setToolTipText("Restaura colunas, limiar, formato e cabeçalho para os valores padrão.");

        instalarArrastarArquivo(campoArquivo1, tipoArquivo1);
        instalarArrastarArquivo(campoArquivo2, tipoArquivo2);
        campoColuna1.setToolTipText("Nome ou número (1-based) da coluna. Deixe vazio para detectar.");
        campoColuna2.setToolTipText("Nome ou número (1-based) da coluna. Deixe vazio para detectar.");
        spinnerLimiar.setToolTipText("Similaridade mínima para sugerir que dois nomes são a mesma pessoa.");
        checkSimilaridade.setToolTipText("Sugere pares como \"Lucas Pereira\" e \"Lucas Pereia\".");
        checkTodasAbas.setToolTipText("Compara todas as abas de cada planilha XLSX. As abas são pareadas "
                + "pelo nome e, quando necessário, pela ordem.");
        checkTodasAbas.addActionListener(evento -> atualizarSeletoresAbas());

        tipoArquivo1.addActionListener(evento -> atualizarSeletorAba1());
        tipoArquivo2.addActionListener(evento -> atualizarSeletorAba2());
        campoArquivo1.addActionListener(evento -> atualizarSeletorAba1());
        campoArquivo2.addActionListener(evento -> atualizarSeletorAba2());
        campoArquivo1.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent evento) {
                atualizarSeletorAba1();
            }
        });
        campoArquivo2.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent evento) {
                atualizarSeletorAba2();
            }
        });
    }

    private JPanel criarPainelSuperior() {
        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painelFormulario = criarFormulario();
        painel.add(painelFormulario, BorderLayout.CENTER);
        JPanel sul = new JPanel(new BorderLayout(0, 4));
        sul.add(criarLinhaBotoes(), BorderLayout.NORTH);
        JPanel congelado = new JPanel(new BorderLayout(0, 2));
        congelado.setOpaque(false);
        congelado.add(criarPainelCongelado(), BorderLayout.NORTH);
        congelado.add(criarPainelNovoArquivo(), BorderLayout.SOUTH);
        sul.add(congelado, BorderLayout.SOUTH);
        painel.add(sul, BorderLayout.SOUTH);
        return painel;
    }

    private JPanel criarPainelCongelado() {
        painelCongelado.setOpaque(false);
        painelCongelado.setVisible(false);
        rotuloCongelado.setForeground(TEXTO_SUAVE);
        painelCongelado.add(rotuloCongelado);
        painelCongelado.add(botaoCompararCongelado);
        painelCongelado.add(botaoDescongelar);
        painelCongelado.add(botaoRemoverComparacao);
        return painelCongelado;
    }

    private JPanel criarPainelNovoArquivo() {
        painelNovoArquivo.setOpaque(false);
        painelNovoArquivo.setVisible(false);
        campoNovoArquivo.setEditable(false);
        campoNovoArquivo.setColumns(28);
        campoNovoArquivo.setToolTipText("Arquivo que será comparado com o resultado congelado.");
        comboAbaNovo.setPreferredSize(new Dimension(180, comboAbaNovo.getPreferredSize().height));
        comboAbaNovo.setToolTipText("Aba do novo arquivo que será comparada com o resultado anterior.");
        painelNovoArquivo.add(new JLabel("Novo arquivo:"));
        painelNovoArquivo.add(campoNovoArquivo);
        painelNovoArquivo.add(new JLabel("Aba:"));
        painelNovoArquivo.add(comboAbaNovo);
        painelNovoArquivo.add(botaoCompararNovo);
        return painelNovoArquivo;
    }

    private JPanel criarFormulario() {
        JPanel formulario = new JPanel(new GridBagLayout());
        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(4, 4, 4, 4);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;

        restricoes.gridy = 0;
        restricoes.gridx = 0;
        restricoes.weightx = 0;
        formulario.add(new JLabel("Arquivo 1:"), restricoes);
        restricoes.gridx = 1;
        restricoes.weightx = 1;
        formulario.add(campoArquivo1, restricoes);
        restricoes.gridx = 2;
        restricoes.weightx = 0;
        configurarComboTipo(tipoArquivo1);
        formulario.add(tipoArquivo1, restricoes);
        restricoes.gridx = 3;
        formulario.add(seletorAba1, restricoes);
        restricoes.gridx = 4;
        JButton procurar1 = new JButton("Procurar...");
        procurar1.addActionListener(evento -> escolherArquivo1());
        formulario.add(procurar1, restricoes);

        restricoes.gridy = 1;
        restricoes.gridx = 0;
        restricoes.weightx = 0;
        formulario.add(new JLabel("Arquivo 2:"), restricoes);
        restricoes.gridx = 1;
        restricoes.weightx = 1;
        formulario.add(campoArquivo2, restricoes);
        restricoes.gridx = 2;
        restricoes.weightx = 0;
        configurarComboTipo(tipoArquivo2);
        formulario.add(tipoArquivo2, restricoes);
        restricoes.gridx = 3;
        formulario.add(seletorAba2, restricoes);
        restricoes.gridx = 4;
        JButton procurar2 = new JButton("Procurar...");
        procurar2.addActionListener(evento -> escolherArquivo2());
        formulario.add(procurar2, restricoes);

        restricoes.gridy = 2;
        restricoes.gridx = 0;
        restricoes.gridwidth = 5;
        restricoes.weightx = 1;
        formulario.add(criarLinhaAbas(), restricoes);

        restricoes.gridy = 3;
        restricoes.gridx = 0;
        restricoes.gridwidth = 5;
        restricoes.weightx = 1;
        formulario.add(criarPainelAdicionais(), restricoes);

        restricoes.gridy = 4;
        restricoes.gridx = 0;
        restricoes.gridwidth = 5;
        restricoes.weightx = 1;
        formulario.add(criarPainelOpcoes(), restricoes);
        restricoes.gridwidth = 1;

        return formulario;
    }

    private JPanel criarLinhaAbas() {
        JPanel linha = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        JLabel dica = new JLabel("As abas são carregadas ao escolher a planilha; use < e > para navegar.");
        dica.setForeground(TEXTO_SUAVE);
        dica.setFont(dica.getFont().deriveFont(11f));
        linha.add(checkTodasAbas);
        linha.add(dica);
        return linha;
    }

    private JPanel criarPainelAdicionais() {
        painelAdicionais.setOpaque(false);
        painelAdicionais.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDA), "Arquivos adicionais (comparados com o Arquivo 1)"));

        listaAdicionais.setVisibleRowCount(2);
        listaAdicionais.setFixedCellHeight(20);
        listaAdicionais.setToolTipText("Selecione um arquivo adicional e clique em Remover para retirá-lo.");
        JScrollPane rolagem = new JScrollPane(listaAdicionais);
        rolagem.setPreferredSize(new Dimension(700, 54));
        painelAdicionais.add(rolagem, BorderLayout.CENTER);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        botoes.add(botaoRemoverAdicional);
        painelAdicionais.add(botoes, BorderLayout.EAST);

        painelAdicionais.setVisible(false);
        return painelAdicionais;
    }

    private static void configurarComboTipo(JComboBox<String> combo) {
        combo.setPreferredSize(new Dimension(115, combo.getPreferredSize().height));
        combo.setToolTipText("Tipo do arquivo. Em Automático, o tipo é identificado pela extensão.");
    }

    private JPanel criarPainelOpcoes() {
        painelOpcoes = new JPanel();
        painelOpcoes.setLayout(new BoxLayout(painelOpcoes, BoxLayout.Y_AXIS));
        painelOpcoes.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDA), "Opções avançadas"));

        JPanel linhaColunas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        campoColuna1.setColumns(10);
        campoColuna2.setColumns(10);
        spinnerLimiar.setEditor(new JSpinner.NumberEditor(spinnerLimiar, "0.00"));
        linhaColunas.add(new JLabel("Coluna 1:"));
        linhaColunas.add(campoColuna1);
        linhaColunas.add(new JLabel("Coluna 2:"));
        linhaColunas.add(campoColuna2);
        linhaColunas.add(new JLabel("Limiar:"));
        linhaColunas.add(spinnerLimiar);
        spinnerLimiarExames.setToolTipText(
                "Semelhança mínima (%) para considerar dois exames como o mesmo procedimento "
                        + "na aba Conferência de exames. Padrão: 80%.");
        linhaColunas.add(new JLabel("Semelhança de exames (%):"));
        linhaColunas.add(spinnerLimiarExames);

        JPanel linhaFormato = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        comboDelimitador.setToolTipText("Delimitador dos arquivos CSV. O padrão é detectar automaticamente.");
        comboCodificacao.setToolTipText("Codificação dos arquivos CSV. O padrão é detectar automaticamente.");
        linhaFormato.add(new JLabel("Delimitador (CSV):"));
        linhaFormato.add(comboDelimitador);
        linhaFormato.add(new JLabel("Codificação (CSV):"));
        linhaFormato.add(comboCodificacao);
        linhaFormato.add(Box.createHorizontalStrut(8));
        linhaFormato.add(checkSimilaridade);

        JPanel linhaCabecalho = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        linhaCabecalho.add(checkSemCabecalho1);
        linhaCabecalho.add(checkSemCabecalho2);
        linhaCabecalho.add(botaoPadroes);
        JLabel dica = new JLabel("Deixe as colunas em branco para detecção automática.");
        dica.setForeground(TEXTO_SUAVE);
        dica.setFont(dica.getFont().deriveFont(11f));
        linhaCabecalho.add(Box.createHorizontalStrut(6));
        linhaCabecalho.add(dica);

        painelOpcoes.add(linhaColunas);
        painelOpcoes.add(linhaFormato);
        painelOpcoes.add(linhaCabecalho);
        painelOpcoes.setVisible(false);
        return painelOpcoes;
    }

    private JPanel criarLinhaBotoes() {
        JPanel linha = new JPanel(new BorderLayout());
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        esquerda.add(botaoAdicionar);
        esquerda.add(Box.createHorizontalStrut(8));
        esquerda.add(botaoCongelar);
        esquerda.add(Box.createHorizontalStrut(8));
        esquerda.add(botaoOpcoesAvancadas);
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        direita.add(botaoExportar);
        direita.add(botaoComparar);
        botaoComparar.setFont(botaoComparar.getFont().deriveFont(Font.BOLD));
        linha.add(esquerda, BorderLayout.WEST);
        linha.add(direita, BorderLayout.EAST);
        return linha;
    }

    private JPanel criarPainelResultado() {
        JPanel painel = new JPanel(new BorderLayout(0, 10));
        painel.add(criarCabecalhoResultado(), BorderLayout.NORTH);
        abas.addTab("Resultado", criarPainelInstrucoes());
        painel.add(abas, BorderLayout.CENTER);
        return painel;
    }

    private JPanel criarCabecalhoResultado() {
        JPanel cabecalho = new JPanel();
        cabecalho.setLayout(new BoxLayout(cabecalho, BoxLayout.Y_AXIS));

        painelSeletorAba.setOpaque(false);
        painelSeletorAba.setAlignmentX(Component.LEFT_ALIGNMENT);
        painelSeletorAba.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        painelSeletorAba.add(new JLabel("Comparação:"));
        comboAbasResultado.setPreferredSize(new Dimension(360, comboAbasResultado.getPreferredSize().height));
        comboAbasResultado.setToolTipText("Escolha a aba cujo resultado será exibido.");
        comboAbasResultado.addActionListener(evento -> {
            if (atualizandoSeletor || comparacaoAtual == null) {
                return;
            }
            int indice = comboAbasResultado.getSelectedIndex();
            if (indice >= 0 && indice < comparacaoAtual.resultados().size()) {
                exibirResultado(comparacaoAtual.resultados().get(indice));
            }
        });
        painelSeletorAba.add(comboAbasResultado);

        botaoAbaAnterior.setMargin(new Insets(0, 6, 0, 6));
        botaoAbaAnterior.setFocusable(false);
        botaoAbaAnterior.setToolTipText("Comparação anterior");
        botaoAbaAnterior.setEnabled(false);
        botaoAbaAnterior.addActionListener(evento -> navegarResultado(-1));
        painelSeletorAba.add(botaoAbaAnterior);

        botaoAbaProximo.setMargin(new Insets(0, 6, 0, 6));
        botaoAbaProximo.setFocusable(false);
        botaoAbaProximo.setToolTipText("Próxima comparação");
        botaoAbaProximo.setEnabled(false);
        botaoAbaProximo.addActionListener(evento -> navegarResultado(1));
        painelSeletorAba.add(botaoAbaProximo);

        painelSeletorAba.setVisible(false);
        cabecalho.add(painelSeletorAba);
        cabecalho.add(Box.createVerticalStrut(8));

        rotuloDetalhes.setFont(rotuloDetalhes.getFont().deriveFont(11f));
        rotuloDetalhes.setForeground(TEXTO_SUAVE);
        rotuloDetalhes.setAlignmentX(Component.LEFT_ALIGNMENT);
        cabecalho.add(Box.createVerticalStrut(6));
        cabecalho.add(rotuloDetalhes);

        progresso.setIndeterminate(true);
        progresso.setVisible(false);
        progresso.setAlignmentX(Component.LEFT_ALIGNMENT);
        progresso.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
        cabecalho.add(Box.createVerticalStrut(6));
        cabecalho.add(progresso);

        return cabecalho;
    }

    private JPanel criarPainelInstrucoes() {
        JPanel painel = new JPanel(new GridBagLayout());
        JPanel texto = new JPanel();
        texto.setLayout(new BoxLayout(texto, BoxLayout.Y_AXIS));

        JLabel titulo = new JLabel("Compare os dados contidos em dois arquivos");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 16f));
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        texto.add(titulo);
        texto.add(Box.createVerticalStrut(12));

        String[] passos = {
                "1. Escolha dois arquivos CSV, duas planilhas XLSX ou um de cada tipo.",
                "2. Confira o tipo indicado ao lado de cada campo ou deixe em Automático.",
                "3. Ajuste as opções somente se a detecção automática não for suficiente.",
                "4. Clique em Comparar.",
                "5. Analise os resultados obtidos."
        };
        for (String passo : passos) {
            JLabel linha = new JLabel(passo);
            linha.setForeground(TEXTO_SUAVE);
            linha.setAlignmentX(Component.LEFT_ALIGNMENT);
            texto.add(linha);
            texto.add(Box.createVerticalStrut(4));
        }

        painel.add(texto);
        return painel;
    }

    private JPanel criarBarraStatus() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDA),
                BorderFactory.createEmptyBorder(6, 2, 0, 2)));
        rotuloStatus.setFont(rotuloStatus.getFont().deriveFont(11f));
        rotuloStatus.setForeground(TEXTO_SUAVE);
        barra.add(rotuloStatus, BorderLayout.WEST);

        JLabel versao = new JLabel("v2.0 • Java " + System.getProperty("java.version"));
        versao.setFont(versao.getFont().deriveFont(10f));
        versao.setForeground(TEXTO_SUAVE);
        barra.add(versao, BorderLayout.EAST);
        return barra;
    }

    private JMenuBar criarMenu() {
        JMenuBar barra = new JMenuBar();

        JMenu menuArquivo = new JMenu("Arquivo");
        menuArquivo.setMnemonic(KeyEvent.VK_A);

        JMenuItem itemArquivo1 = new JMenuItem("Escolher arquivo 1...");
        itemArquivo1.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
        itemArquivo1.addActionListener(evento -> escolherArquivo1());

        JMenuItem itemArquivo2 = new JMenuItem("Escolher arquivo 2...");
        itemArquivo2.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O,
                InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
        itemArquivo2.addActionListener(evento -> escolherArquivo2());

        JMenuItem itemAdicionar = new JMenuItem("Adicionar arquivos...");
        itemAdicionar.addActionListener(evento -> adicionarArquivos());

        menuExportar = new JMenuItem("Exportar relatório...");
        menuExportar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
        menuExportar.setEnabled(false);
        menuExportar.addActionListener(evento -> exportarRelatorio());

        JMenuItem itemSair = new JMenuItem("Sair");
        itemSair.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        itemSair.addActionListener(evento -> solicitarSaida());

        menuArquivo.add(itemArquivo1);
        menuArquivo.add(itemArquivo2);
        menuArquivo.add(itemAdicionar);
        menuArquivo.addSeparator();
        menuArquivo.add(menuExportar);
        menuArquivo.addSeparator();
        menuArquivo.add(itemSair);

        JMenu menuAjuda = new JMenu("Ajuda");
        menuAjuda.setMnemonic(KeyEvent.VK_J);
        JMenuItem itemComoFunciona = new JMenuItem("Como funciona");
        itemComoFunciona.addActionListener(evento -> mostrarComoFunciona());
        JMenuItem itemSobre = new JMenuItem("Sobre");
        itemSobre.addActionListener(evento -> mostrarSobre());
        menuAjuda.add(itemComoFunciona);
        menuAjuda.add(itemSobre);

        JMenu menuFerramentas = new JMenu("Ferramentas");
        JMenuItem itemConverterPdf = new JMenuItem("Converter PDF em XLSX...");
        itemConverterPdf.addActionListener(evento ->
                new DialogoConversaoPdf(this).setVisible(true));
        menuFerramentas.add(itemConverterPdf);

        barra.add(menuArquivo);
        barra.add(menuFerramentas);
        barra.add(menuAjuda);
        return barra;
    }

    private void escolherArquivo1() {
        Path escolhido = escolherArquivo("Selecionar o arquivo 1");
        if (escolhido != null) {
            campoArquivo1.setText(escolhido.toString());
            ajustarTipoPelaExtensao(tipoArquivo1, escolhido);
            atualizarSeletorAba1();
        }
    }

    private void adicionarArquivos() {
        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle("Adicionar arquivos para verificar");
        seletor.setMultiSelectionEnabled(true);
        seletor.setFileFilter(new FileNameExtensionFilter(
                "Arquivos CSV e Excel (*.csv, *.xlsx, *.xls)", "csv", "xlsx", "xls"));
        if (ultimoDiretorio != null) {
            seletor.setCurrentDirectory(ultimoDiretorio.toFile());
        }
        if (seletor.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File[] escolhidos = seletor.getSelectedFiles();
        if (escolhidos == null || escolhidos.length == 0) {
            escolhidos = seletor.getSelectedFile() == null
                    ? new File[0]
                    : new File[]{seletor.getSelectedFile()};
        }
        if (escolhidos.length > 0 && escolhidos[0].getParentFile() != null) {
            ultimoDiretorio = escolhidos[0].getParentFile().toPath();
        }

        int adicionados = 0;
        List<String> recusados = new ArrayList<>();
        for (File escolhido : escolhidos) {
            Path caminho = escolhido.toPath().toAbsolutePath().normalize();
            if (TipoArquivo.detectar(caminho).isEmpty()) {
                recusados.add(escolhido.getName() + " (extensão não reconhecida)");
                continue;
            }
            if (mesmoArquivoDoCampo(caminho, campoArquivo1)
                    || mesmoArquivoDoCampo(caminho, campoArquivo2)
                    || modeloAdicionais.contains(caminho.toString())) {
                recusados.add(escolhido.getName() + " (já está na lista)");
                continue;
            }
            modeloAdicionais.addElement(caminho.toString());
            adicionados++;
        }

        if (adicionados > 0) {
            atualizarPainelAdicionais();
            rotuloStatus.setText(adicionados + " arquivo(s) adicional(is). "
                    + "Eles serão comparados com o Arquivo 1.");
        }
        if (!recusados.isEmpty()) {
            aviso("Alguns arquivos não foram adicionados:\n\n" + String.join("\n", recusados));
        }
    }

    private void removerAdicionalSelecionado() {
        int indice = listaAdicionais.getSelectedIndex();
        if (indice < 0) {
            return;
        }
        modeloAdicionais.remove(indice);
        atualizarPainelAdicionais();
        rotuloStatus.setText(modeloAdicionais.isEmpty()
                ? "Nenhum arquivo adicional. Somente o Arquivo 1 e o Arquivo 2 serão comparados."
                : modeloAdicionais.size() + " arquivo(s) adicional(is) serão comparados com o Arquivo 1.");
    }

    private void atualizarPainelAdicionais() {
        painelAdicionais.setVisible(!modeloAdicionais.isEmpty());
        botaoRemoverAdicional.setEnabled(listaAdicionais.getSelectedIndex() >= 0);
        if (painelAdicionais.getParent() != null) {
            painelAdicionais.getParent().revalidate();
            painelAdicionais.getParent().repaint();
        }
    }

    private static boolean mesmoArquivoDoCampo(Path caminho, JTextField campo) {
        Path outro = caminhoSemValidar(campo.getText());
        return outro != null && caminho.equals(outro.toAbsolutePath().normalize());
    }

    private void escolherArquivo2() {
        Path escolhido = escolherArquivo("Selecionar o arquivo 2");
        if (escolhido != null) {
            campoArquivo2.setText(escolhido.toString());
            ajustarTipoPelaExtensao(tipoArquivo2, escolhido);
            atualizarSeletorAba2();
        }
    }

    private Path escolherArquivo(String titulo) {
        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle(titulo);
        seletor.setFileFilter(new FileNameExtensionFilter(
                "Arquivos CSV e Excel (*.csv, *.xlsx, *.xls)", "csv", "xlsx", "xls"));
        if (ultimoDiretorio != null) {
            seletor.setCurrentDirectory(ultimoDiretorio.toFile());
        }
        if (seletor.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File arquivo = seletor.getSelectedFile();
            ultimoDiretorio = arquivo.getParentFile() == null
                    ? ultimoDiretorio
                    : arquivo.getParentFile().toPath();
            return arquivo.toPath();
        }
        return null;
    }

    private static void ajustarTipoPelaExtensao(JComboBox<String> combo, Path arquivo) {
        TipoArquivo.detectar(arquivo).ifPresent(tipo ->
                combo.setSelectedIndex(tipo == TipoArquivo.CSV ? 1 : 2));
    }

    private static void preencherArquivoInicial(JTextField campo, JComboBox<String> tipo, String valor) {
        if (valor == null || valor.isBlank()) {
            return;
        }
        campo.setText(valor);
        try {
            ajustarTipoPelaExtensao(tipo, Path.of(valor));
        } catch (InvalidPathException ignored) {
            // O caminho será validado quando o usuário clicar em Comparar.
        }
    }

    private void atualizarSeletorAba1() {
        atualizarSeletorAba(seletorAba1, campoArquivo1, tipoArquivo1);
    }

    private void atualizarSeletorAba2() {
        atualizarSeletorAba(seletorAba2, campoArquivo2, tipoArquivo2);
    }

    private void atualizarSeletorAba(SeletorAba seletor, JTextField campo, JComboBox<String> tipo) {
        Path arquivo = caminhoSemValidar(campo.getText());
        TipoArquivo tipoArquivo = tipoSelecionado(tipo, arquivo);
        seletor.atualizar(arquivo, tipoArquivo, !checkTodasAbas.isSelected());
    }

    private void atualizarSeletoresAbas() {
        atualizarSeletorAba1();
        atualizarSeletorAba2();
    }

    private void restaurarPadroes() {
        campoColuna1.setText("");
        campoColuna2.setText("");
        spinnerLimiar.setValue(0.88);
        spinnerLimiarExames.setValue(80);
        comboDelimitador.setSelectedIndex(0);
        comboCodificacao.setSelectedIndex(0);
        checkSimilaridade.setSelected(true);
        checkSemCabecalho1.setSelected(false);
        checkSemCabecalho2.setSelected(false);
        rotuloStatus.setText("Opções avançadas restauradas para o padrão.");
    }

    private static Path caminhoSemValidar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Path.of(texto.strip());
        } catch (InvalidPathException e) {
            return null;
        }
    }

    private void comparar() {
        Path arquivo1 = caminhoDoCampo(campoArquivo1, "Selecione o arquivo 1.");
        if (arquivo1 == null) {
            return;
        }
        Path arquivo2 = caminhoDoCampo(campoArquivo2, "Selecione o arquivo 2.");
        if (arquivo2 == null) {
            return;
        }
        if (arquivo1.equals(arquivo2)) {
            aviso("Os dois arquivos selecionados são iguais.");
            return;
        }

        TipoArquivo tipo1 = tipoSelecionado(tipoArquivo1, arquivo1);
        if (tipo1 == null) {
            aviso("Não foi possível identificar o tipo do arquivo 1. Selecione CSV ou XLSX.");
            tipoArquivo1.requestFocusInWindow();
            return;
        }
        TipoArquivo tipo2 = tipoSelecionado(tipoArquivo2, arquivo2);
        if (tipo2 == null) {
            aviso("Não foi possível identificar o tipo do arquivo 2. Selecione CSV ou XLSX.");
            tipoArquivo2.requestFocusInWindow();
            return;
        }

        List<Path> adicionais = lerArquivosAdicionais();
        if (adicionais == null) {
            return;
        }

        ParametrosComparacao base = criarParametros(
                arquivo1, tipo1, vazioParaNulo(campoColuna1.getText()),
                seletorAba1.abaSelecionada(), checkSemCabecalho1.isSelected(),
                arquivo2, tipo2, vazioParaNulo(campoColuna2.getText()),
                seletorAba2.abaSelecionada(), checkSemCabecalho2.isSelected());

        if (adicionais.isEmpty()) {
            iniciarComparacao(List.of(base), List.of(), false);
            return;
        }

        List<ParametrosComparacao> pares = new ArrayList<>();
        List<String> prefixos = new ArrayList<>();
        pares.add(base);
        prefixos.add("1 x 2");

        for (int i = 0; i < adicionais.size(); i++) {
            Path adicional = adicionais.get(i);
            TipoArquivo tipoAdicional = TipoArquivo.detectar(adicional).orElse(null);
            if (tipoAdicional == null) {
                aviso("Não foi possível identificar o tipo do arquivo adicional:\n" + adicional);
                return;
            }
            pares.add(criarParametros(
                    arquivo1, tipo1, vazioParaNulo(campoColuna1.getText()),
                    seletorAba1.abaSelecionada(), checkSemCabecalho1.isSelected(),
                    adicional, tipoAdicional, null, null, false));
            prefixos.add("1 x " + (i + 3));
        }

        iniciarComparacao(pares, prefixos, true);
    }

    /** Congela a união dos registros comparados para servir de base aos próximos arquivos. */
    private void congelarResultado() {
        if (comparacaoAtual == null) {
            aviso("Faça uma comparação antes de congelar o resultado.");
            return;
        }
        baseCongelada = ComparacaoAcumulada.consolidar(comparacaoAtual);
        resultadosCongelados = new ArrayList<>(comparacaoAtual.resultados());
        avisosCongelados = new ArrayList<>(comparacaoAtual.avisos());
        exibindoCongelado = true;
        rotulosCongelados = new ArrayList<>();
        for (ResultadoComparacao resultado : resultadosCongelados) {
            rotulosCongelados.add("Congelado — " + rotuloOrigem(resultado.origem1())
                    + " x " + rotuloOrigem(resultado.origem2()));
        }
        limparNovoArquivoCongelado();
        atualizarPainelCongelado();
        rotuloStatus.setText("Resultado anterior congelado: " + baseCongelada.totalRegistros()
                + " registro(s). Escolha um novo arquivo e a aba para conferir outro arquivo.");
    }

    private void descongelar() {
        baseCongelada = null;
        resultadosCongelados = new ArrayList<>();
        rotulosCongelados = new ArrayList<>();
        avisosCongelados = new ArrayList<>();
        exibindoCongelado = false;
        limparNovoArquivoCongelado();
        atualizarPainelCongelado();
        rotuloStatus.setText("Resultado congelado removido.");
    }

    private void atualizarPainelCongelado() {
        boolean ativo = baseCongelada != null;
        painelCongelado.setVisible(ativo);
        if (ativo) {
            rotuloCongelado.setText("Resultado anterior (congelado): "
                    + baseCongelada.totalRegistros() + " registro(s)");
            botaoCompararCongelado.setEnabled(true);
            botaoDescongelar.setEnabled(true);
        } else {
            botaoCompararCongelado.setEnabled(false);
            botaoDescongelar.setEnabled(false);
        }
        boolean temNovo = ativo && novoArquivoSelecionado != null;
        painelNovoArquivo.setVisible(temNovo);
        botaoCompararNovo.setEnabled(temNovo && trabalhoAtual == null);
        comboAbaNovo.setEnabled(temNovo && tipoNovoArquivo == TipoArquivo.XLSX
                && comboAbaNovo.getItemCount() > 0 && trabalhoAtual == null);
        botaoRemoverComparacao.setEnabled(ativo && exibindoCongelado
                && comparacaoAtual != null && !comparacaoAtual.resultados().isEmpty());
        if (painelCongelado.getParent() != null) {
            painelCongelado.getParent().revalidate();
            painelCongelado.getParent().repaint();
        }
    }

    private void removerComparacaoAtual() {
        if (!exibindoCongelado || comparacaoAtual == null) {
            return;
        }
        int total = comparacaoAtual.resultados().size();
        if (total == 0) {
            return;
        }
        int indice = comboAbasResultado.getSelectedIndex();
        if (indice < 0 || indice >= total) {
            indice = 0;
        }
        String descricao = comparacaoAtual.rotulo(indice);
        String mensagem = total == 1
                ? "Remover a única comparação exibida?\n\n" + descricao
                + "\n\nO resultado congelado também será descartado."
                : "Remover a comparação selecionada?\n\n" + descricao
                + "\n\nA base congelada não será alterada.";
        int resposta = JOptionPane.showConfirmDialog(this, mensagem, "Remover comparação",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        removerComparacao(indice);
    }

    private void removerComparacao(int indice) {
        if (!exibindoCongelado || comparacaoAtual == null) {
            return;
        }
        int total = comparacaoAtual.resultados().size();
        if (indice < 0 || indice >= total) {
            return;
        }

        List<ResultadoComparacao> resultados = new ArrayList<>();
        List<String> rotulos = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            if (i == indice) {
                continue;
            }
            resultados.add(comparacaoAtual.resultados().get(i));
            rotulos.add(comparacaoAtual.rotulo(i));
        }

        if (resultados.isEmpty()) {
            descongelar();
            limparResultado();
            rotuloStatus.setText("Comparação removida. Nenhuma comparação restante.");
            return;
        }

        resultadosCongelados = new ArrayList<>(resultados);
        rotulosCongelados = new ArrayList<>(rotulos);
        ComparacaoMultipla nova = new ComparacaoMultipla(resultados,
                comparacaoAtual.avisos(), rotulos);
        mostrarComparacao(nova);
        if (comboAbasResultado.getItemCount() > 0) {
            comboAbasResultado.setSelectedIndex(
                    Math.min(indice, comboAbasResultado.getItemCount() - 1));
        }
        atualizarPainelCongelado();
        rotuloStatus.setText("Comparação removida. " + resultados.size() + " restante(s).");
    }

    private void escolherNovoArquivoCongelado() {
        if (baseCongelada == null) {
            aviso("Congele um resultado antes de comparar um novo arquivo.");
            return;
        }

        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle("Escolher novo arquivo para comparar com o resultado anterior");
        if (ultimoDiretorio != null) {
            seletor.setCurrentDirectory(ultimoDiretorio.toFile());
        }
        FileNameExtensionFilter arquivos = new FileNameExtensionFilter(
                "Arquivos CSV/XLSX (*.csv, *.xlsx, *.xls)", "csv", "xlsx", "xls");
        seletor.addChoosableFileFilter(arquivos);
        seletor.setFileFilter(arquivos);

        if (seletor.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path novo = seletor.getSelectedFile().toPath();
        TipoArquivo tipo = TipoArquivo.detectar(novo).orElse(null);
        if (tipo == null) {
            aviso("Não foi possível identificar o tipo do arquivo:\n" + novo);
            return;
        }
        ultimoDiretorio = novo.toAbsolutePath().getParent();
        novoArquivoSelecionado = novo;
        tipoNovoArquivo = tipo;
        campoNovoArquivo.setText(novo.getFileName().toString());
        campoNovoArquivo.setToolTipText(novo.toAbsolutePath().toString());
        preencherAbaNovo(novo, tipo);
        painelNovoArquivo.setVisible(true);
        botaoCompararNovo.setEnabled(true);
        if (painelNovoArquivo.getParent() != null) {
            painelNovoArquivo.getParent().revalidate();
            painelNovoArquivo.getParent().repaint();
        }
        rotuloStatus.setText("Novo arquivo selecionado. Escolha a aba e clique em Comparar.");
    }

    private void preencherAbaNovo(Path novo, TipoArquivo tipo) {
        comboAbaNovo.removeAllItems();
        if (tipo == TipoArquivo.CSV) {
            comboAbaNovo.addItem("—");
            comboAbaNovo.setEnabled(false);
            return;
        }
        try {
            List<String> abas = LeitorXlsx.listarAbas(novo);
            for (String aba : abas) {
                comboAbaNovo.addItem(aba);
            }
            comboAbaNovo.setEnabled(!abas.isEmpty());
            String emUso = abaEmUso(novo);
            if (emUso != null && abas.contains(emUso)) {
                comboAbaNovo.setSelectedItem(emUso);
            } else if (!abas.isEmpty()) {
                comboAbaNovo.setSelectedIndex(0);
            }
        } catch (LeituraException e) {
            comboAbaNovo.addItem("—");
            comboAbaNovo.setEnabled(false);
            aviso("Não foi possível listar as abas do novo arquivo:\n" + e.getMessage());
        }
    }

    private void compararNovoComCongelado() {
        if (baseCongelada == null) {
            aviso("Congele um resultado antes de comparar um novo arquivo.");
            return;
        }
        if (novoArquivoSelecionado == null || tipoNovoArquivo == null) {
            aviso("Escolha um novo arquivo primeiro.");
            return;
        }
        String aba = null;
        if (tipoNovoArquivo == TipoArquivo.XLSX) {
            Object selecionada = comboAbaNovo.getSelectedItem();
            if (selecionada != null && !"—".equals(selecionada)
                    && !selecionada.toString().isBlank()) {
                aba = selecionada.toString();
            }
        }
        iniciarComparacaoCongelada(novoArquivoSelecionado, tipoNovoArquivo, aba);
    }

    private void limparNovoArquivoCongelado() {
        novoArquivoSelecionado = null;
        tipoNovoArquivo = null;
        campoNovoArquivo.setText("");
        campoNovoArquivo.setToolTipText(null);
        comboAbaNovo.removeAllItems();
        comboAbaNovo.setEnabled(false);
        botaoCompararNovo.setEnabled(false);
        painelNovoArquivo.setVisible(false);
    }

    /**
     * Aba que já está em uso para este arquivo em uma comparação congelada.
     * Enquanto o arquivo estiver em uso, a escolha permanece fixa.
     */
    private String abaEmUso(Path arquivo) {
        Path alvo = arquivo.toAbsolutePath().normalize();
        for (ResultadoComparacao resultado : resultadosCongelados) {
            FonteNomes fonte = resultado.origem2();
            if (fonte == null || fonte.arquivo() == null) {
                continue;
            }
            if (!fonte.arquivo().toAbsolutePath().normalize().equals(alvo)) {
                continue;
            }
            if (fonte.aba() != null && !fonte.aba().isBlank()) {
                return fonte.aba();
            }
        }
        return null;
    }

    private void iniciarComparacaoCongelada(Path novo, TipoArquivo tipo, String aba) {
        if (baseCongelada == null) {
            return;
        }
        final FonteNomes base = baseCongelada;
        final List<ResultadoComparacao> resultadosBase = new ArrayList<>(resultadosCongelados);
        final List<String> rotulosBase = new ArrayList<>(rotulosCongelados);
        final List<String> avisosBase = new ArrayList<>(avisosCongelados);
        String descricaoNovo = novo.getFileName()
                + (aba == null || aba.isBlank() ? "" : " [" + aba + "]");

        limparResultado();
        botaoComparar.setEnabled(false);
        botaoCompararCongelado.setEnabled(false);
        botaoDescongelar.setEnabled(false);
        botaoCompararNovo.setEnabled(false);
        comboAbaNovo.setEnabled(false);
        botaoExportar.setEnabled(false);
        if (menuExportar != null) {
            menuExportar.setEnabled(false);
        }
        rotuloDetalhes.setText("Comparando " + descricaoNovo + " com o resultado anterior...");
        rotuloStatus.setText("Processando...");
        progresso.setVisible(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        trabalhoAtual = new SwingWorker<>() {
            @Override
            protected ComparacaoMultipla doInBackground() {
                FonteNomes fonte = lerFonte(novo, tipo, aba);
                ResultadoComparacao resultado = new ComparadorNomes(
                        ((Number) spinnerLimiar.getValue()).doubleValue(),
                        checkSimilaridade.isSelected()).comparar(base, fonte);

                List<ResultadoComparacao> resultados = new ArrayList<>(resultadosBase);
                List<String> rotulos = new ArrayList<>(rotulosBase);
                resultados.add(resultado);
                rotulos.add("Resultado anterior x " + descricaoNovo);
                return new ComparacaoMultipla(resultados, avisosBase, rotulos);
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                progresso.setVisible(false);
                botaoComparar.setEnabled(true);
                try {
                    ComparacaoMultipla comparacao = get();
                    exibindoCongelado = true;
                    mostrarComparacao(comparacao);
                    if (comboAbasResultado.getItemCount() > 0) {
                        comboAbasResultado.setSelectedIndex(
                                comboAbasResultado.getItemCount() - 1);
                    }
                    resultadosCongelados = new ArrayList<>(comparacao.resultados());
                    rotulosCongelados = new ArrayList<>();
                    for (int i = 0; i < comparacao.resultados().size(); i++) {
                        rotulosCongelados.add(comparacao.rotulo(i));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    falhar("A comparação foi interrompida.");
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause() == null ? e : e.getCause();
                    String mensagem = causa instanceof LeituraException
                            || causa instanceof IllegalArgumentException
                            ? causa.getMessage()
                            : "Falha inesperada ao comparar: "
                            + (causa.getMessage() == null
                            ? causa.getClass().getSimpleName()
                            : causa.getMessage());
                    falhar(mensagem);
                } finally {
                    trabalhoAtual = null;
                    atualizarPainelCongelado();
                }
            }
        };
        trabalhoAtual.execute();
    }

    /** Lê o novo arquivo na aba escolhida (ou na primeira) e detecta as colunas. */
    private FonteNomes lerFonte(Path arquivo, TipoArquivo tipo, String aba) {
        if (tipo == TipoArquivo.CSV) {
            return DetectorColuna.detectar(
                    LeitorCsv.ler(arquivo, delimitadorSelecionado(), codificacaoSelecionada()),
                    null, false, arquivo, tipo);
        }
        return DetectorColuna.detectar(LeitorXlsx.ler(arquivo, aba),
                null, false, arquivo, tipo);
    }

    private static String rotuloOrigem(FonteNomes fonte) {
        String nome = fonte.arquivo().getFileName().toString();
        if ("resultado-anterior.csv".equals(nome)) {
            return "Resultado anterior";
        }
        if (fonte.aba() == null || fonte.aba().isBlank()) {
            return nome;
        }
        return nome + " [" + fonte.aba() + "]";
    }

    private List<Path> lerArquivosAdicionais() {
        List<Path> caminhos = new ArrayList<>();
        for (int i = 0; i < modeloAdicionais.size(); i++) {
            Path caminho = caminhoSemValidar(modeloAdicionais.get(i));
            if (caminho == null || !Files.isRegularFile(caminho)) {
                aviso("Arquivo adicional não encontrado:\n" + modeloAdicionais.get(i));
                return null;
            }
            caminhos.add(caminho);
        }
        return caminhos;
    }

    private ParametrosComparacao criarParametros(Path arquivo1, TipoArquivo tipo1, String coluna1,
                                                 String aba1, boolean semCabecalho1,
                                                 Path arquivo2, TipoArquivo tipo2, String coluna2,
                                                 String aba2, boolean semCabecalho2) {
        return new ParametrosComparacao(
                arquivo1,
                tipo1,
                arquivo2,
                tipo2,
                coluna1,
                coluna2,
                aba1,
                aba2,
                delimitadorSelecionado(),
                codificacaoSelecionada(),
                semCabecalho1,
                semCabecalho2,
                checkTodasAbas.isSelected(),
                ((Number) spinnerLimiar.getValue()).doubleValue(),
                checkSimilaridade.isSelected());
    }

    private Path caminhoDoCampo(JTextField campo, String mensagem) {
        String texto = campo.getText() == null ? "" : campo.getText().strip();
        if (texto.isEmpty()) {
            aviso(mensagem);
            campo.requestFocusInWindow();
            return null;
        }
        Path caminho;
        try {
            caminho = Path.of(texto);
        } catch (InvalidPathException e) {
            aviso("Caminho inválido:\n" + texto);
            campo.requestFocusInWindow();
            return null;
        }
        if (!Files.isRegularFile(caminho)) {
            aviso("Arquivo não encontrado:\n" + caminho.toAbsolutePath());
            campo.requestFocusInWindow();
            return null;
        }
        return caminho;
    }

    private static TipoArquivo tipoSelecionado(JComboBox<String> combo, Path arquivo) {
        return switch (combo.getSelectedIndex()) {
            case 1 -> TipoArquivo.CSV;
            case 2 -> TipoArquivo.XLSX;
            default -> TipoArquivo.detectar(arquivo).orElse(null);
        };
    }

    private Character delimitadorSelecionado() {
        return switch (comboDelimitador.getSelectedIndex()) {
            case 1 -> ';';
            case 2 -> ',';
            case 3 -> '\t';
            case 4 -> '|';
            default -> null;
        };
    }

    private Charset codificacaoSelecionada() {
        return switch (comboCodificacao.getSelectedIndex()) {
            case 1 -> StandardCharsets.UTF_8;
            case 2 -> Charset.forName("windows-1252");
            case 3 -> StandardCharsets.ISO_8859_1;
            default -> null;
        };
    }

    private void iniciarComparacao(List<ParametrosComparacao> pares, List<String> prefixos, boolean varios) {
        limparResultado();
        botaoComparar.setEnabled(false);
        botaoExportar.setEnabled(false);
        if (menuExportar != null) {
            menuExportar.setEnabled(false);
        }
        rotuloDetalhes.setText("Lendo os arquivos e comparando os nomes...");
        rotuloStatus.setText("Processando...");
        progresso.setVisible(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        trabalhoAtual = new SwingWorker<>() {
            @Override
            protected ComparacaoMultipla doInBackground() {
                return varios
                        ? ServicoComparacao.compararPares(pares, prefixos)
                        : ServicoComparacao.comparar(pares.get(0));
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                progresso.setVisible(false);
                botaoComparar.setEnabled(true);
                try {
                    mostrarComparacao(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    falhar("A comparação foi interrompida.");
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause() == null ? e : e.getCause();
                    String mensagem = causa instanceof LeituraException
                            || causa instanceof IllegalArgumentException
                            ? causa.getMessage()
                            : "Falha inesperada ao comparar: "
                            + (causa.getMessage() == null ? causa.getClass().getSimpleName() : causa.getMessage());
                    falhar(mensagem);
                } finally {
                    trabalhoAtual = null;
                }
            }
        };
        trabalhoAtual.execute();
    }

    private void mostrarComparacao(ComparacaoMultipla comparacao) {
        comparacaoAtual = comparacao;

        if (comparacao.unica()) {
            painelSeletorAba.setVisible(false);
        } else {
            atualizandoSeletor = true;
            comboAbasResultado.removeAllItems();
            for (int i = 0; i < comparacao.resultados().size(); i++) {
                ResultadoComparacao resultado = comparacao.resultados().get(i);
                String sufixo = resultado.temDiferencas() ? "  • com diferenças" : "  • sem diferenças";
                comboAbasResultado.addItem((i + 1) + ". " + comparacao.rotulo(i) + sufixo);
            }
            comboAbasResultado.setSelectedIndex(0);
            atualizandoSeletor = false;
            painelSeletorAba.setVisible(true);
        }
        botaoAbaAnterior.setEnabled(!comparacao.unica());
        botaoAbaProximo.setEnabled(!comparacao.unica());

        exibirResultado(comparacao.resultados().get(0));
        botaoExportar.setEnabled(true);
        botaoCongelar.setEnabled(true);
        if (menuExportar != null) {
            menuExportar.setEnabled(true);
        }

        String status;
        if (comparacao.unica()) {
            status = "Comparação concluída. Revise as abas e, se quiser, exporte o relatório.";
        } else {
            status = "Comparação concluída: " + comparacao.resultados().size() + " comparação(ões), "
                    + comparacao.comparacoesComDiferencas() + " com diferenças.";
        }
        boolean semExames = comparacao.resultados().stream()
                .anyMatch(resultado -> !resultado.examesComparaveis());
        if (semExames) {
            status += " • Exames não comparados: um dos arquivos não possui exames.";
        }
        boolean semConvenios = comparacao.resultados().stream()
                .anyMatch(resultado -> !resultado.conveniosComparaveis());
        if (semConvenios) {
            status += " • Convênios não comparados: um dos arquivos não possui convênios.";
        }
        if (!comparacao.avisos().isEmpty()) {
            status += " • " + comparacao.avisos().size() + " aviso(s)";
            rotuloStatus.setToolTipText(String.join("\n", comparacao.avisos()));
        } else {
            rotuloStatus.setToolTipText(null);
        }
        rotuloStatus.setText(status);
        if (baseCongelada != null) {
            atualizarPainelCongelado();
        }
    }

    private void navegarResultado(int delta) {
        if (comparacaoAtual == null || comparacaoAtual.unica()) {
            return;
        }
        int total = comboAbasResultado.getItemCount();
        if (total <= 0) {
            return;
        }
        int indice = Math.floorMod(comboAbasResultado.getSelectedIndex() + delta, total);
        comboAbasResultado.setSelectedIndex(indice);
    }

    private void exibirResultado(ResultadoComparacao resultado) {
        resultadoAtual = resultado;
        boolean anterior = comparacaoComResultadoAnterior(resultado);

        if (anterior) {
            rotuloDetalhes.setText("Resultado anterior (congelado): "
                    + resultado.origem1().totalRegistros() + " registro(s)"
                    + "   |   Novo arquivo (" + resultado.origem2().tipo().rotulo() + "): "
                    + resultado.origem2().coluna() + " • "
                    + resultado.origem2().totalRegistros() + " registro(s)");
            rotuloDetalhes.setToolTipText("Resultado anterior: união dos registros dos arquivos "
                    + "congelados. | Aba do novo arquivo: "
                    + valorOuPadrao(resultado.origem2().local()));
        } else {
            String nome1 = nomeArquivoSemExtensao(resultado.origem1());
            String nome2 = nomeArquivoSemExtensao(resultado.origem2());
            rotuloDetalhes.setText(nome1 + " (" + resultado.origem1().tipo().rotulo() + "): "
                    + resultado.origem1().coluna() + " • " + resultado.origem1().totalRegistros()
                    + " registro(s)   |   " + nome2 + " ("
                    + resultado.origem2().tipo().rotulo() + "): "
                    + resultado.origem2().coluna() + " • "
                    + resultado.origem2().totalRegistros() + " registro(s)");
            rotuloDetalhes.setToolTipText("Aba 1: " + valorOuPadrao(resultado.origem1().local())
                    + " | Aba 2: " + valorOuPadrao(resultado.origem2().local()));
        }

        preencherAbas(resultado);
        setTitle(TITULO + " — " + nomeArquivo(resultado.origem1())
                + " x " + nomeArquivo(resultado.origem2()));
        if (aoExibirResultado != null) {
            aoExibirResultado.accept(resultado);
        }
    }

    /** O resultado selecionado compara o novo arquivo com a base congelada? */
    private boolean comparacaoComResultadoAnterior(ResultadoComparacao resultado) {
        return baseCongelada != null && resultado.origem1() == baseCongelada;
    }

    private static String nomeArquivo(FonteNomes fonte) {
        String nome = fonte.arquivo().getFileName().toString();
        return "resultado-anterior.csv".equals(nome) ? "Resultado anterior" : nome;
    }

    private static String nomeArquivoSemExtensao(FonteNomes fonte) {
        String nome = fonte.arquivo().getFileName().toString();
        int ponto = nome.lastIndexOf('.');
        String base = ponto > 0 ? nome.substring(0, ponto) : nome;
        return base.isBlank() ? "novo arquivo" : base;
    }

    private static String nomeArquivoCurto(FonteNomes fonte) {
        String nome = nomeArquivoSemExtensao(fonte);
        if (nome.length() <= 14) {
            return nome;
        }
        return nome.substring(0, 13).stripTrailing() + "…";
    }

    private static String nomeArquivoColuna(FonteNomes fonte) {
        return abreviarNome(nomeArquivoSemExtensao(fonte));
    }

    private static String abreviarNome(String nome) {
        if (nome.length() <= 20) {
            return nome;
        }
        return nome.substring(0, 19).stripTrailing() + "…";
    }

    private static String valorOuPadrao(String valor) {
        return valor == null || valor.isBlank() ? "não se aplica" : valor;
    }

    private void falhar(String mensagem) {
        rotuloDetalhes.setText(" ");
        rotuloStatus.setText("Erro na comparação.");
        JOptionPane.showMessageDialog(this, mensagem, "Erro", JOptionPane.ERROR_MESSAGE);
    }

    /** Limiar de semelhança de exames convertido de porcentagem para 0.0–1.0. */
    private double limiarExames() {
        return ((Number) spinnerLimiarExames.getValue()).doubleValue() / 100.0;
    }

    private void preencherAbas(ResultadoComparacao resultado) {
        abas.removeAll();
        filtrosPorPainel.clear();

        boolean anterior = comparacaoComResultadoAnterior(resultado);
        boolean compararExames = resultado.examesComparaveis();
        boolean compararConvenios = resultado.conveniosComparaveis();
        String nome1 = nomeArquivoColuna(resultado.origem1());
        String nome2 = nomeArquivoColuna(resultado.origem2());
        String curto1 = nomeArquivoCurto(resultado.origem1());
        String curto2 = nomeArquivoCurto(resultado.origem2());
        List<Object[]> inconsistencias = anterior
                ? linhasInconsistencias(resultado, compararExames, compararConvenios)
                : List.of();

        if (anterior) {
            adicionarAbaResultadoFinal(inconsistencias);
        }
        adicionarAbaConsolidado(resultado);

        List<Object[]> iguais = resultado.iguais().stream()
                .map(igual -> new Object[]{
                        igual.nome1(), igual.linha1(),
                        lista(igual.exames1()), lista(igual.convenios1()),
                        igual.nome2(), igual.linha2(),
                        lista(igual.exames2()), lista(igual.convenios2()),
                        SituacaoNome.descrever(igual, compararExames, compararConvenios),
                        dataComparacao(igual.datas1(), igual.datas2())})
                .toList();
        abas.addTab("Nomes iguais (" + iguais.size() + ")", criarTabela(
                new String[]{anterior ? "Nome (anterior)" : "Nome — " + nome1, "Linha",
                        anterior ? "Exames (anterior)" : "Exames — " + nome1,
                        anterior ? "Convênios (anterior)" : "Convênios — " + nome1,
                        anterior ? "Nome (novo)" : "Nome — " + nome2, "Linha",
                        anterior ? "Exames (novo)" : "Exames — " + nome2,
                        anterior ? "Convênios (novo)" : "Convênios — " + nome2, "Situação", "Data"},
                new Class<?>[]{String.class, Integer.class, String.class, String.class,
                        String.class, Integer.class, String.class, String.class, String.class,
                        String.class},
                iguais, new int[]{200, 55, 170, 100, 200, 55, 170, 100, 180, 120}));

        List<Object[]> conferencias = ConferenciaExames.gerar(resultado, limiarExames()).stream()
                .map(conferencia -> new Object[]{
                        conferencia.paciente(), conferencia.exame(),
                        conferencia.feitoTexto(), conferencia.motivo(), conferencia.dataTexto()})
                .toList();
        String tituloConferencia = resultado.examesComparaveis()
                ? "Conferência de exames (" + conferencias.size() + ")"
                : "Conferência (n.d.)";
        abas.addTab(tituloConferencia, criarTabela(
                new String[]{"Nome", "Exame", "Feito", "Motivo", "Data"},
                new Class<?>[]{String.class, String.class, String.class, String.class,
                        String.class},
                conferencias, new int[]{170, 250, 50, 400, 160}));

        if (compararConvenios) {
            List<ConvenioPaciente> convenios = ConvenioPaciente.comparar(resultado);
            long diferentes = convenios.stream()
                    .filter(ConvenioPaciente::diferentes)
                    .count();
            abas.addTab("Convênios (" + convenios.size() + ")", criarTabela(
                    new String[]{"Nome",
                            anterior ? "Exames (anterior)" : "Exames — " + nome1,
                            anterior ? "Convênio (anterior)" : "Convênio — " + nome1,
                            anterior ? "Exames (novo)" : "Exames — " + nome2,
                            anterior ? "Convênio (novo)" : "Convênio — " + nome2},
                    new Class<?>[]{String.class, String.class, String.class,
                            String.class, String.class},
                    convenios.stream()
                            .map(convenio -> new Object[]{
                                    convenio.nome(),
                                    convenio.exames1Texto(),
                                    convenio.convenios1Texto(),
                                    convenio.exames2Texto(),
                                    convenio.convenios2Texto()})
                            .toList(),
                    new int[]{240, 220, 150, 220, 150}));
            abas.setToolTipTextAt(abas.getTabCount() - 1,
                    diferentes + " de " + convenios.size()
                            + " pacientes com convênios diferentes ou sem correspondência "
                            + "no outro arquivo. SUS CONTRATO é equivalente a SUS.");
        }

        List<Object[]> somente1 = resultado.somente1().stream()
                .map(registro -> new Object[]{registro.linha(), registro.original(),
                        registro.exame(), registro.convenio(), Datas.ouTraco(registro.data())})
                .toList();
        String tituloSomente1 = anterior
                ? "Só no Resultado anterior (" + somente1.size() + ")"
                : "Só em " + curto1 + " (" + somente1.size() + ")";
        abas.addTab(tituloSomente1, criarTabela(
                new String[]{"Linha", "Nome", "Exame", "Convênio", "Data"},
                new Class<?>[]{Integer.class, String.class, String.class, String.class,
                        String.class},
                somente1, new int[]{70, 300, 300, 120, 120}));
        if (anterior) {
            abas.setToolTipTextAt(abas.getTabCount() - 1,
                    "Registros que estão no Resultado anterior (congelado) e não estão no novo arquivo.");
        } else {
            abas.setToolTipTextAt(abas.getTabCount() - 1,
                    "Registros que estão em " + resultado.origem1().arquivo().getFileName()
                            + " e não estão em " + resultado.origem2().arquivo().getFileName() + ".");
        }

        List<Object[]> somente2 = resultado.somente2().stream()
                .map(registro -> new Object[]{registro.linha(), registro.original(),
                        registro.exame(), registro.convenio(), Datas.ouTraco(registro.data())})
                .toList();
        String tituloSomente2 = anterior
                ? "Só no " + curto2 + " (" + somente2.size() + ")"
                : "Só em " + curto2 + " (" + somente2.size() + ")";
        abas.addTab(tituloSomente2, criarTabela(
                new String[]{"Linha", "Nome", "Exame", "Convênio", "Data"},
                new Class<?>[]{Integer.class, String.class, String.class, String.class,
                        String.class},
                somente2, new int[]{70, 300, 300, 120, 120}));
        if (anterior) {
            abas.setToolTipTextAt(abas.getTabCount() - 1,
                    "Registros que estão no arquivo " + resultado.origem2().arquivo().getFileName()
                            + " e não estavam no Resultado anterior.");
        } else {
            abas.setToolTipTextAt(abas.getTabCount() - 1,
                    "Registros que estão em " + resultado.origem2().arquivo().getFileName()
                            + " e não estão em " + resultado.origem1().arquivo().getFileName() + ".");
        }

        List<Object[]> semelhantes = resultado.semelhantes().stream()
                .map(par -> new Object[]{
                        par.nome1(), par.linha1(), lista(par.exames1()), lista(par.convenios1()),
                        par.nome2(), par.linha2(), lista(par.exames2()), lista(par.convenios2()),
                        formatarPercentual(par.similaridade()),
                        dataComparacao(par.datas1(), par.datas2())})
                .toList();
        abas.addTab("Nomes semelhantes (" + semelhantes.size() + ")", criarTabela(
                new String[]{anterior ? "Nome (anterior)" : "Nome — " + nome1, "Linha",
                        anterior ? "Exames (anterior)" : "Exames — " + nome1,
                        anterior ? "Convênios (anterior)" : "Convênios — " + nome1,
                        anterior ? "Nome (novo)" : "Nome — " + nome2, "Linha",
                        anterior ? "Exames (novo)" : "Exames — " + nome2,
                        anterior ? "Convênios (novo)" : "Convênios — " + nome2, "Similaridade",
                        "Data"},
                new Class<?>[]{String.class, Integer.class, String.class, String.class,
                        String.class, Integer.class, String.class, String.class, String.class,
                        String.class},
                semelhantes, new int[]{170, 50, 140, 80, 170, 50, 140, 80, 80, 120}));

        List<Object[]> duplicados = new ArrayList<>();
        for (Duplicado duplicado : resultado.duplicados1()) {
            duplicados.add(new Object[]{
                    anterior ? "Resultado anterior"
                            : nomeArquivoSemExtensao(resultado.origem1()), duplicado.nome(),
                    duplicado.exame(), duplicado.convenio(), linhas(duplicado.linhas()),
                    Datas.ouTraco(duplicado.datas())});
        }
        for (Duplicado duplicado : resultado.duplicados2()) {
            duplicados.add(new Object[]{
                    anterior ? "Novo arquivo"
                            : nomeArquivoSemExtensao(resultado.origem2()), duplicado.nome(),
                    duplicado.exame(), duplicado.convenio(), linhas(duplicado.linhas()),
                    Datas.ouTraco(duplicado.datas())});
        }
        abas.addTab("Nomes duplicados (" + duplicados.size() + ")", criarTabela(
                new String[]{"Arquivo", "Nome", "Exame", "Convênio", "Linhas", "Data"},
                new Class<?>[]{String.class, String.class, String.class, String.class,
                        String.class, String.class},
                duplicados, new int[]{180, 260, 230, 90, 120, 120}));

        abas.setSelectedIndex(0);
    }

    /**
     * Aba com todos os pacientes e dados reunidos do resultado anterior e do novo
     * arquivo. Convênios e datas são distribuídos em colunas separadas.
     */
    private void adicionarAbaConsolidado(ResultadoComparacao resultado) {
        List<FonteNomes> fontes = fontesConsolidado(resultado);
        adicionarAbaConsolidado(ConsolidadoNomes.consolidar(
                fontes.toArray(FonteNomes[]::new)));
    }

    private void adicionarAbaConsolidado(ConsolidadoNomes consolidado) {
        int origens = consolidado.origens();
        List<Integer> origensComData = consolidado.origensComData();

        String[] colunas = new String[2 + origens + origensComData.size()];
        colunas[0] = "Nome";
        colunas[1] = "Exames";
        int posicao = 2;
        for (int i = 1; i <= origens; i++) {
            colunas[posicao++] = "Convênio " + i;
        }
        int numeroData = 1;
        for (int indice : origensComData) {
            colunas[posicao++] = "Data " + numeroData++;
        }

        Class<?>[] tipos = new Class<?>[colunas.length];
        for (int i = 0; i < tipos.length; i++) {
            tipos[i] = String.class;
        }
        tipos[1] = ExamesConsolidados.class;

        int[] larguras = new int[colunas.length];
        larguras[0] = 220;
        larguras[1] = 360;
        for (int i = 2; i < 2 + origens; i++) {
            larguras[i] = 130;
        }
        for (int i = 2 + origens; i < larguras.length; i++) {
            larguras[i] = 110;
        }

        List<String> nomesOrigens = consolidado.nomesOrigens();

        List<Object[]> linhas = new ArrayList<>(consolidado.linhas().size());
        for (ConsolidadoNomes.Linha linha : consolidado.linhas()) {
            Object[] valores = new Object[colunas.length];
            valores[0] = linha.nome();
            valores[1] = new ExamesConsolidados(linha.examesDetalhados(), nomesOrigens);
            int coluna = 2;
            for (int i = 0; i < origens; i++) {
                valores[coluna++] = textoOuTraco(linha.conveniosPorOrigem().get(i));
            }
            for (int indice : origensComData) {
                valores[coluna++] = textoOuTraco(linha.datasPorOrigem().get(indice));
            }
            linhas.add(valores);
        }

        JPanel painel = new JPanel(new BorderLayout());
        painel.add(criarLegendaOrigens(nomesOrigens), BorderLayout.NORTH);
        painel.add(criarTabela(colunas, tipos, linhas, larguras, true), BorderLayout.CENTER);
        abas.addTab("Consolidado (" + linhas.size() + ")", painel);
    }

    /**
     * Legenda das cores usadas na coluna Exames do Consolidado, com o nome do
     * arquivo de cada origem. Nomes longos são abreviados; o nome completo
     * aparece no tooltip.
     */
    private static JPanel criarLegendaOrigens(List<String> nomesOrigens) {
        JPanel painel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        painel.setBackground(new Color(248, 250, 252));
        painel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDA));

        JLabel titulo = new JLabel("Cor dos exames por arquivo:");
        titulo.setForeground(TEXTO_SUAVE);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 11f));
        painel.add(titulo);

        for (int i = 0; i < nomesOrigens.size(); i++) {
            String nome = nomesOrigens.get(i);
            painel.add(itemLegenda(CoresExames.porIndice(i),
                    abreviarNome(nome), nome));
        }
        if (nomesOrigens.size() > 1) {
            painel.add(itemLegenda(CoresExames.compartilhada(),
                    "presente em mais de um arquivo",
                    "Exames que aparecem em mais de um dos arquivos comparados."));
        }
        return painel;
    }

    private static JPanel itemLegenda(Color cor, String texto) {
        return itemLegenda(cor, texto, null);
    }

    private static JPanel itemLegenda(Color cor, String texto, String dica) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        item.setOpaque(false);

        JLabel amostra = new JLabel();
        amostra.setOpaque(true);
        amostra.setBackground(cor);
        amostra.setPreferredSize(new Dimension(12, 12));
        amostra.setBorder(BorderFactory.createLineBorder(cor.darker()));

        JLabel rotulo = new JLabel(texto);
        rotulo.setForeground(CoresExames.doTexto(cor));
        rotulo.setFont(rotulo.getFont().deriveFont(Font.BOLD, 11f));
        if (dica != null) {
            item.setToolTipText(dica);
            rotulo.setToolTipText(dica);
            amostra.setToolTipText(dica);
        }

        item.add(amostra);
        item.add(rotulo);
        return item;
    }

    /**
     * Origens usadas no consolidado, na ordem dos arquivos: os dois arquivos do
     * resultado anterior e o novo arquivo. Se houver uma base consolidada
     * intermediária, ela é descartada em favor dos arquivos originais.
     */
    private List<FonteNomes> fontesConsolidado(ResultadoComparacao resultado) {
        List<FonteNomes> fontes = new ArrayList<>();
        if (!resultadosCongelados.isEmpty()) {
            for (ResultadoComparacao anterior : resultadosCongelados) {
                adicionarFonte(fontes, anterior.origem1());
                adicionarFonte(fontes, anterior.origem2());
            }
            boolean temArquivoReal = fontes.stream().anyMatch(fonte -> !fonteConsolidada(fonte));
            if (temArquivoReal) {
                fontes.removeIf(this::fonteConsolidada);
            }
        } else {
            adicionarFonte(fontes, resultado.origem1());
        }
        adicionarFonte(fontes, resultado.origem2());
        return fontes;
    }

    private boolean fonteConsolidada(FonteNomes fonte) {
        return "resultado-anterior.csv".equals(fonte.arquivo().getFileName().toString());
    }

    private static void adicionarFonte(List<FonteNomes> fontes, FonteNomes fonte) {
        if (fonte == null || fontes.stream().anyMatch(existente ->
                existente.arquivo().equals(fonte.arquivo())
                        && java.util.Objects.equals(existente.aba(), fonte.aba())
                        && java.util.Objects.equals(existente.local(), fonte.local()))) {
            return;
        }
        fontes.add(fonte);
    }

    /**
     * Aba de fechamento: lista o que ainda precisa de revisão, já considerando
     * SUS CONTRATO como equivalente a SUS.
     */
    private void adicionarAbaResultadoFinal(List<Object[]> pendentes) {
        abas.addTab("Resultado final (" + pendentes.size() + ")", criarTabela(
                new String[]{"Motivo", "Nome (anterior)", "Linha", "Exames (anterior)",
                        "Convênios (anterior)", "Nome (novo)", "Linha", "Exames (novo)",
                        "Convênios (novo)", "Data"},
                new Class<?>[]{String.class, String.class, Integer.class, String.class,
                        String.class, String.class, Integer.class, String.class, String.class,
                        String.class},
                pendentes, new int[]{220, 180, 55, 180, 120, 180, 55, 180, 120, 120}, true));
        abas.setToolTipTextAt(abas.getTabCount() - 1,
                "SUS CONTRATO foi considerado equivalente a SUS.");
    }

    /**
     * Consolida, em uma única lista, os registros que exigem conferência quando o
     * novo arquivo é comparado com o resultado congelado de dois arquivos.
     */
    private static List<Object[]> linhasInconsistencias(ResultadoComparacao resultado,
                                                        boolean compararExames,
                                                        boolean compararConvenios) {
        List<Object[]> linhas = new ArrayList<>();

        for (NomeIgual igual : resultado.iguais()) {
            String motivo = SituacaoNome.descrever(igual, compararExames, compararConvenios);
            if ("Idêntico".equals(motivo)) {
                continue;
            }
            linhas.add(new Object[]{motivo,
                    igual.nome1(), igual.linha1(), lista(igual.exames1()),
                    lista(igual.convenios1()),
                    igual.nome2(), igual.linha2(), lista(igual.exames2()),
                    lista(igual.convenios2()),
                    dataComparacao(igual.datas1(), igual.datas2())});
        }
        for (RegistroNome registro : resultado.somente1()) {
            linhas.add(new Object[]{"Só no resultado anterior",
                    registro.original(), registro.linha(), textoOuTraco(registro.exame()),
                    textoOuTraco(registro.convenio()),
                    "—", null, "—", "—", textoOuTraco(registro.data())});
        }
        for (RegistroNome registro : resultado.somente2()) {
            linhas.add(new Object[]{"Só no novo arquivo",
                    "—", null, "—", "—",
                    registro.original(), registro.linha(), textoOuTraco(registro.exame()),
                    textoOuTraco(registro.convenio()), textoOuTraco(registro.data())});
        }
        for (ParSemelhante par : resultado.semelhantes()) {
            linhas.add(new Object[]{
                    "Nome semelhante (" + formatarPercentual(par.similaridade()) + ")",
                    par.nome1(), par.linha1(), lista(par.exames1()), lista(par.convenios1()),
                    par.nome2(), par.linha2(), lista(par.exames2()), lista(par.convenios2()),
                    dataComparacao(par.datas1(), par.datas2())});
        }
        for (Duplicado duplicado : resultado.duplicados1()) {
            linhas.add(new Object[]{
                    "Duplicado no resultado anterior (linhas " + linhas(duplicado.linhas()) + ")",
                    duplicado.nome(), null, textoOuTraco(duplicado.exame()),
                    textoOuTraco(duplicado.convenio()),
                    "—", null, "—", "—", Datas.ouTraco(duplicado.datas())});
        }
        for (Duplicado duplicado : resultado.duplicados2()) {
            linhas.add(new Object[]{
                    "Duplicado no novo arquivo (linhas " + linhas(duplicado.linhas()) + ")",
                    "—", null, "—", "—",
                    duplicado.nome(), null, textoOuTraco(duplicado.exame()),
                    textoOuTraco(duplicado.convenio()), Datas.ouTraco(duplicado.datas())});
        }

        return linhas;
    }

    private static String lista(List<String> valores) {
        return valores == null || valores.isEmpty() ? "—" : String.join("; ", valores);
    }

    private static String textoOuTraco(String valor) {
        return valor == null || valor.isBlank() ? "—" : valor;
    }

    private static String dataComparacao(List<String> datas1, List<String> datas2) {
        String texto = Datas.comparacao(datas1, datas2);
        return texto.isEmpty() ? "—" : texto;
    }

    /**
     * Ajusta a altura de cada linha conforme a quantidade de exames exibida em
     * várias linhas na coluna Exames.
     */
    private static void ajustarAlturasExames(JTable tabela, int colunaExames) {
        if (colunaExames < 0) {
            return;
        }
        int alturaLinha = tabela.getFontMetrics(tabela.getFont()).getHeight();
        for (int linha = 0; linha < tabela.getRowCount(); linha++) {
            Object valor = tabela.getValueAt(linha, colunaExames);
            int linhas = valor == null
                    ? 1
                    : Math.max(1, String.valueOf(valor).split("\n", -1).length);
            tabela.setRowHeight(linha, Math.max(24, linhas * alturaLinha + 6));
        }
    }

    private JPanel criarTabela(String[] colunas, Class<?>[] tipos, List<Object[]> dados,
                               int[] larguras) {
        return criarTabela(colunas, tipos, dados, larguras, false);
    }

    private JPanel criarTabela(String[] colunas, Class<?>[] tipos, List<Object[]> dados,
                               int[] larguras, boolean dicaEmTodasAsCelulas) {
        JPanel painel = new JPanel(new BorderLayout());
        if (dados.isEmpty()) {
            JLabel vazio = new JLabel("Nenhum registro nesta categoria.");
            vazio.setForeground(TEXTO_SUAVE);
            JPanel centro = new JPanel(new GridBagLayout());
            centro.add(vazio);
            painel.add(centro, BorderLayout.CENTER);
            return painel;
        }

        DefaultTableModel modelo = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coluna) {
                return tipos[coluna];
            }
        };
        for (Object[] linha : dados) {
            modelo.addRow(linha);
        }

        int colunaExames = -1;
        for (int i = 0; i < colunas.length; i++) {
            if ("Exames".equals(colunas[i])) {
                colunaExames = i;
                break;
            }
        }
        final int colunaExamesFinal = colunaExames;

        JTable tabela = new JTable(modelo) {
            @Override
            public String getToolTipText(MouseEvent evento) {
                int linha = rowAtPoint(evento.getPoint());
                int coluna = columnAtPoint(evento.getPoint());
                if (linha >= 0 && coluna >= 0) {
                    int colunaModelo = convertColumnIndexToModel(coluna);
                    String nomeColuna = getModel().getColumnName(colunaModelo);
                    if (dicaEmTodasAsCelulas
                            || "Situação".equals(nomeColuna) || "Motivo".equals(nomeColuna)) {
                        Object valor = getValueAt(linha, coluna);
                        if (valor instanceof ExamesConsolidados exames) {
                            return exames.descricao();
                        }
                        return valor == null ? null : valor.toString();
                    }
                }
                return super.getToolTipText(evento);
            }
        };
        TableRowSorter<TableModel> sorter = new TableRowSorter<>(modelo);
        tabela.setRowSorter(sorter);
        tabela.setRowHeight(24);
        tabela.setFillsViewportHeight(true);
        tabela.setShowVerticalLines(false);
        tabela.setGridColor(new Color(230, 235, 240));
        tabela.setIntercellSpacing(new Dimension(0, 1));
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getTableHeader().setFont(tabela.getTableHeader().getFont().deriveFont(Font.BOLD, 12f));
        tabela.setDefaultRenderer(Object.class, new CelulaRenderer(SwingConstants.LEFT));
        tabela.setDefaultRenderer(Integer.class, new CelulaRenderer(SwingConstants.RIGHT));
        for (int i = 0; i < larguras.length && i < tabela.getColumnModel().getColumnCount(); i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
        if (colunaExames >= 0) {
            tabela.getColumnModel().getColumn(colunaExames).setCellRenderer(new ExamesRenderer());
            ajustarAlturasExames(tabela, colunaExames);
            sorter.addRowSorterListener(evento -> SwingUtilities.invokeLater(
                    () -> ajustarAlturasExames(tabela, colunaExamesFinal)));
        }
        for (int i = 0; i < colunas.length; i++) {
            if ("Situação".equals(colunas[i]) || "Motivo".equals(colunas[i])) {
                tabela.setRowHeight(40);
                tabela.getColumnModel().getColumn(i).setCellRenderer(new SituacaoRenderer());
                break;
            }
        }

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(BorderFactory.createLineBorder(BORDA));

        BarraFiltro barra = criarBarraFiltro(tabela, modelo, sorter, colunas);
        filtrosPorPainel.put(painel, barra.campo());
        painel.add(barra.componente(), BorderLayout.NORTH);
        painel.add(rolagem, BorderLayout.CENTER);
        return painel;
    }

    /**
     * Cria a barra de busca da aba: uma ou mais caixas de pesquisa, coluna,
     * botão para adicionar, limpar e contagem de linhas visíveis.
     */
    private BarraFiltro criarBarraFiltro(JTable tabela, DefaultTableModel modelo,
                                         TableRowSorter<TableModel> sorter, String[] colunas) {
        FiltrosTabela filtros = new FiltrosTabela(tabela, modelo, sorter, colunas);
        return new BarraFiltro(filtros, filtros.campoPrincipal());
    }

    private static String textoDe(Object valor) {
        return valor == null ? "" : String.valueOf(valor);
    }

    /** Escapa os caracteres que teriam significado no HTML dos renderers. */
    private static String escaparHtml(String texto) {
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static String corHex(Color cor) {
        return CoresExames.hexadecimal(cor);
    }

    /** Leva o foco ao filtro da aba de resultado atualmente selecionada. */
    private void focarFiltroAtual() {
        JTextField campo = filtrosPorPainel.get(abas.getSelectedComponent());
        if (campo != null) {
            campo.requestFocusInWindow();
            campo.selectAll();
        }
    }

    private record BarraFiltro(JPanel componente, JTextField campo) {
    }

    /**
     * Faixa horizontal de filtros: os componentes ficam sempre na mesma linha e
     * a barra de rolagem aparece quando não cabem na largura da janela.
     */
    private static final class FaixaFiltros extends JPanel implements Scrollable {

        private FaixaFiltros() {
            super(new FlowLayout(FlowLayout.LEFT, 6, 2));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visivel, int orientacao, int direcao) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visivel, int orientacao, int direcao) {
            return Math.max(18, visivel.width - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return false;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * Barra de filtros com várias caixas de pesquisa combinadas com lógica E.
     * O botão "+" adiciona uma nova caixa ao lado das existentes.
     */
    private static final class FiltrosTabela extends JPanel {

        private final JTable tabela;
        private final DefaultTableModel modelo;
        private final TableRowSorter<TableModel> sorter;
        private final String[] colunas;
        private final FaixaFiltros linha = new FaixaFiltros();
        private final JButton adicionar = new JButton("+");
        private final JLabel contagem = new JLabel();
        private final List<Filtro> filtros = new ArrayList<>();
        private final JScrollPane rolagem;

        private FiltrosTabela(JTable tabela, DefaultTableModel modelo,
                              TableRowSorter<TableModel> sorter, String[] colunas) {
            super(new BorderLayout(8, 0));
            this.tabela = tabela;
            this.modelo = modelo;
            this.sorter = sorter;
            this.colunas = colunas;
            setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

            adicionar.setToolTipText(
                    "Adicionar outra caixa de pesquisa (os filtros são combinados com E).");
            adicionar.setMargin(new Insets(2, 9, 2, 9));
            adicionar.addActionListener(evento -> {
                adicionarFiltro();
                revalidate();
                repaint();
                aplicar();
            });

            contagem.setForeground(TEXTO_SUAVE);
            contagem.setFont(contagem.getFont().deriveFont(11f));

            JButton limpar = new JButton("Limpar");
            limpar.setToolTipText("Limpa todas as caixas de pesquisa desta aba.");
            limpar.addActionListener(evento -> limparTudo());

            JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
            direita.add(adicionar);
            direita.add(limpar);
            direita.add(contagem);

            rolagem = new JScrollPane(linha,
                    JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            rolagem.setBorder(null);
            rolagem.setViewportBorder(null);
            rolagem.getViewport().setOpaque(false);
            rolagem.setOpaque(false);
            rolagem.getHorizontalScrollBar().setUnitIncrement(18);
            rolagem.setPreferredSize(new Dimension(320, 36));
            rolagem.getViewport().addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent evento) {
                    ajustarAltura();
                }
            });
            add(rolagem, BorderLayout.CENTER);
            add(direita, BorderLayout.EAST);

            adicionarFiltro();
            aplicar();
            SwingUtilities.invokeLater(this::ajustarAltura);
        }

        private JTextField campoPrincipal() {
            return filtros.get(0).campo();
        }

        private void adicionarFiltro() {
            boolean primeiro = filtros.isEmpty();

            JTextField campo = new JTextField();
            campo.setColumns(primeiro ? 18 : 11);
            campo.setToolTipText("Digite parte do texto para filtrar. Ignora acentos e "
                    + "maiúsculas. Esc limpa esta caixa.");

            JComboBox<String> combo = new JComboBox<>();
            combo.addItem("Todas as colunas");
            for (String coluna : colunas) {
                combo.addItem(coluna);
            }
            combo.setPreferredSize(new Dimension(primeiro ? 150 : 120,
                    combo.getPreferredSize().height));
            combo.setToolTipText("Coluna em que esta caixa será aplicada.");

            JPanel painel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            painel.add(new JLabel(primeiro ? "Filtrar:" : "E:"));
            painel.add(campo);
            painel.add(combo);

            Filtro filtro = new Filtro(campo, combo, painel);
            if (!primeiro) {
                JButton remover = new JButton("×");
                remover.setMargin(new Insets(0, 5, 0, 5));
                remover.setToolTipText("Remover esta caixa de pesquisa.");
                remover.addActionListener(evento -> {
                    filtros.remove(filtro);
                    linha.remove(painel);
                    revalidate();
                    repaint();
                    aplicar();
                    SwingUtilities.invokeLater(FiltrosTabela.this::ajustarAltura);
                });
                painel.add(remover);
            }

            campo.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent evento) {
                    aplicar();
                }

                @Override
                public void removeUpdate(DocumentEvent evento) {
                    aplicar();
                }

                @Override
                public void changedUpdate(DocumentEvent evento) {
                    aplicar();
                }
            });
            combo.addActionListener(evento -> aplicar());
            campo.getInputMap(JComponent.WHEN_FOCUSED)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "limparCaixa");
            campo.getActionMap().put("limparCaixa", new AbstractAction() {
                @Override
                public void actionPerformed(java.awt.event.ActionEvent evento) {
                    campo.setText("");
                }
            });

            filtros.add(filtro);
            linha.add(painel);
            if (!primeiro) {
                garantirVisibilidade(painel);
            }
        }

        /**
         * Desliza a faixa apenas o necessário para mostrar a nova caixa,
         * preservando o máximo possível das caixas anteriores.
         */
        private void garantirVisibilidade(JPanel painel) {
            SwingUtilities.invokeLater(() -> {
                linha.doLayout();
                ajustarAltura();
                rolagem.getViewport().scrollRectToVisible(painel.getBounds());
            });
        }

        /** Ajusta a altura da faixa para reservar espaço para a barra de rolagem só quando necessário. */
        private void ajustarAltura() {
            int alturaConteudo = linha.getPreferredSize().height + 4;
            boolean precisaBarra = linha.getPreferredSize().width
                    > rolagem.getViewport().getExtentSize().width;
            int alturaBarra = precisaBarra
                    ? rolagem.getHorizontalScrollBar().getPreferredSize().height
                    : 0;
            Dimension atual = rolagem.getPreferredSize();
            Dimension nova = new Dimension(atual.width, alturaConteudo + alturaBarra);
            if (!nova.equals(atual)) {
                rolagem.setPreferredSize(nova);
                revalidate();
            }
        }

        private void limparTudo() {
            while (filtros.size() > 1) {
                Filtro filtro = filtros.remove(filtros.size() - 1);
                linha.remove(filtro.painel());
            }
            for (Filtro filtro : filtros) {
                filtro.campo().setText("");
                filtro.combo().setSelectedIndex(0);
            }
            revalidate();
            repaint();
            aplicar();
            SwingUtilities.invokeLater(() -> {
                ajustarAltura();
                rolagem.getHorizontalScrollBar().setValue(0);
            });
        }

        private void aplicar() {
            List<FiltroTabela.Criterio> criterios = new ArrayList<>();
            for (Filtro filtro : filtros) {
                String texto = filtro.campo().getText();
                if (texto == null || texto.isBlank()) {
                    continue;
                }
                criterios.add(new FiltroTabela.Criterio(
                        filtro.combo().getSelectedIndex() - 1, texto));
            }

            if (criterios.isEmpty()) {
                sorter.setRowFilter(null);
            } else {
                sorter.setRowFilter(new RowFilter<TableModel, Integer>() {
                    @Override
                    public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                        List<String> valores = new ArrayList<>(entry.getValueCount());
                        for (int c = 0; c < entry.getValueCount(); c++) {
                            valores.add(textoDe(entry.getValue(c)));
                        }
                        return FiltroTabela.corresponde(valores, criterios);
                    }
                });
            }
            contagem.setText(tabela.getRowCount() + " de " + modelo.getRowCount());
        }

        private record Filtro(JTextField campo, JComboBox<String> combo, JPanel painel) {
        }
    }

    /**
     * Monta uma comparação com apenas o resultado selecionado no seletor.
     * Assim, o relatório reflete exatamente o que está sendo exibido na tela.
     */
    private ComparacaoMultipla comparacaoParaExportar(int indice) {
        if (indice < 0 || indice >= comparacaoAtual.resultados().size()) {
            indice = comboAbasResultado.getSelectedIndex();
        }
        if (indice < 0 || indice >= comparacaoAtual.resultados().size()) {
            indice = 0;
        }
        ResultadoComparacao exibido = comparacaoAtual.resultados().get(indice);
        return new ComparacaoMultipla(List.of(exibido), comparacaoAtual.avisos(),
                List.of(comparacaoAtual.rotulo(indice)));
    }

    private List<DialogoExportarRelatorio.OpcaoComparacao> opcoesExportacao() {
        List<DialogoExportarRelatorio.OpcaoComparacao> opcoes = new ArrayList<>();
        for (int i = 0; i < comparacaoAtual.resultados().size(); i++) {
            ResultadoComparacao resultado = comparacaoAtual.resultados().get(i);
            boolean anterior = comparacaoComResultadoAnterior(resultado);
            Map<SecaoRelatorio, String> rotulos = new EnumMap<>(SecaoRelatorio.class);
            String curto1 = nomeArquivoCurto(resultado.origem1());
            String curto2 = nomeArquivoCurto(resultado.origem2());
            rotulos.put(SecaoRelatorio.RESUMO, "Resumo");
            rotulos.put(SecaoRelatorio.IGUAIS, "Nomes iguais");
            rotulos.put(SecaoRelatorio.CONFERENCIA, resultado.examesComparaveis()
                    ? "Conferência de exames"
                    : "Conferência (n.d.)");
            rotulos.put(SecaoRelatorio.CONVENIOS, "Convênios");
            rotulos.put(SecaoRelatorio.SOMENTE1, anterior
                    ? "Só no Resultado anterior"
                    : "Só em " + curto1);
            rotulos.put(SecaoRelatorio.SOMENTE2, anterior
                    ? "Só no " + curto2
                    : "Só em " + curto2);
            rotulos.put(SecaoRelatorio.SEMELHANTES, "Nomes semelhantes");
            rotulos.put(SecaoRelatorio.DUPLICADOS, "Nomes duplicados");
            rotulos.put(SecaoRelatorio.CONSOLIDADO, "Consolidado");
            rotulos.put(SecaoRelatorio.RESULTADO_FINAL, "Resultado final");

            boolean consolidadoDisponivel = !fontesConsolidado(resultado).isEmpty();
            String rotulo = (i + 1) + ". " + comparacaoAtual.rotulo(i)
                    + (resultado.temDiferencas() ? " • com diferenças" : " • sem diferenças");
            opcoes.add(new DialogoExportarRelatorio.OpcaoComparacao(
                    rotulo, rotulos, consolidadoDisponivel,
                    resultado.conveniosComparaveis(), anterior));
        }
        return opcoes;
    }

    private void exportarRelatorio() {
        if (comparacaoAtual == null || comparacaoAtual.resultados().isEmpty()) {
            return;
        }
        if (consolidadoExibido != null) {
            exportarConsolidado();
            return;
        }

        List<DialogoExportarRelatorio.OpcaoComparacao> opcoes = opcoesExportacao();
        DialogoExportarRelatorio.EscolhaExportacao escolha =
                DialogoExportarRelatorio.escolher(this, opcoes,
                        comboAbasResultado.getSelectedIndex());
        if (escolha == null) {
            return;
        }

        Path destino = escolherDestinoRelatorio("relatorio.xlsx");
        if (destino == null) {
            return;
        }

        try {
            int indice = Math.max(0, Math.min(escolha.comparacao(),
                    comparacaoAtual.resultados().size() - 1));
            ResultadoComparacao escolhido = comparacaoAtual.resultados().get(indice);
            ConsolidadoNomes consolidado = null;
            List<FonteNomes> fontes = fontesConsolidado(escolhido);
            if (!fontes.isEmpty()) {
                consolidado = ConsolidadoNomes.consolidar(
                        fontes.toArray(FonteNomes[]::new));
            }
            Map<SecaoRelatorio, String> rotulos = opcoes.get(indice).rotulosSecoes();
            ExportadorRelatorio.exportar(comparacaoParaExportar(indice),
                    destino, limiarExames(), escolha.secoes(), consolidado, rotulos);
            if (!comparacaoAtual.unica()) {
                comboAbasResultado.setSelectedIndex(indice);
            }
            ultimoDiretorio = destino.toAbsolutePath().getParent();
            rotuloStatus.setText("Relatório salvo em: " + destino.toAbsolutePath());
            int resposta = JOptionPane.showConfirmDialog(this,
                    "Relatório salvo em:\n" + destino.toAbsolutePath() + "\n\nDeseja abrir agora?",
                    "Relatório salvo", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (resposta == JOptionPane.YES_OPTION) {
                abrirArquivo(destino);
            }
        } catch (LeituraException e) {
            erro("Não foi possível salvar o relatório.", e.getMessage());
        }
    }

    private Path escolherDestinoRelatorio(String nomePadrao) {
        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle("Salvar relatório");
        if (ultimoDiretorio != null) {
            seletor.setCurrentDirectory(ultimoDiretorio.toFile());
        }
        seletor.setSelectedFile(new File(nomePadrao));
        FileNameExtensionFilter xlsx = new FileNameExtensionFilter("Relatório XLSX (*.xlsx)", "xlsx");
        FileNameExtensionFilter html = new FileNameExtensionFilter("Relatório HTML (*.html)", "html", "htm");
        FileNameExtensionFilter csv = new FileNameExtensionFilter("Arquivo CSV (*.csv)", "csv");
        FileNameExtensionFilter txt = new FileNameExtensionFilter("Texto (*.txt)", "txt");
        seletor.addChoosableFileFilter(xlsx);
        seletor.addChoosableFileFilter(html);
        seletor.addChoosableFileFilter(csv);
        seletor.addChoosableFileFilter(txt);
        seletor.setFileFilter(xlsx);

        if (seletor.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }

        Path destino = seletor.getSelectedFile().toPath();
        if (!destino.getFileName().toString().contains(".")) {
            String extensao = ".xlsx";
            if (seletor.getFileFilter() instanceof FileNameExtensionFilter filtro
                    && filtro.getExtensions().length > 0) {
                extensao = "." + filtro.getExtensions()[0];
            }
            destino = destino.resolveSibling(destino.getFileName() + extensao);
        }

        if (Files.exists(destino)) {
            int resposta = JOptionPane.showConfirmDialog(this,
                    "O arquivo já existe. Deseja substituí-lo?\n\n" + destino.toAbsolutePath(),
                    "Confirmar substituição", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (resposta != JOptionPane.YES_OPTION) {
                return null;
            }
        }
        return destino;
    }

    /** Exporta somente a aba Consolidado, sem passar pela escolha de seções. */
    private void exportarConsolidado() {
        Path destino = escolherDestinoRelatorio("consolidado.xlsx");
        if (destino == null) {
            return;
        }
        try {
            ExportadorRelatorio.exportar(comparacaoAtual, destino, limiarExames(),
                    EnumSet.of(SecaoRelatorio.CONSOLIDADO), consolidadoExibido,
                    Map.of(SecaoRelatorio.CONSOLIDADO, "Consolidado"));
            ultimoDiretorio = destino.toAbsolutePath().getParent();
            rotuloStatus.setText("Consolidado salvo em: " + destino.toAbsolutePath());
            JOptionPane.showMessageDialog(this,
                    "Consolidado salvo em:\n" + destino.toAbsolutePath(),
                    "Consolidado exportado", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException e) {
            erro("Não foi possível salvar o consolidado.", e.getMessage());
        }
    }

    private void abrirArquivo(Path arquivo) {
        try {
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(arquivo.toFile());
            }
        } catch (IOException e) {
            erro("Não foi possível abrir o arquivo.", e.getMessage());
        }
    }

    /**
     * Confirma o encerramento da janela. Se houver comparação em andamento, avisa que
     * o processamento será interrompido; se houver resultado na tela, avisa que ele
     * será fechado. O botão padrão é "Cancelar".
     */
    private void solicitarSaida() {
        if (fecharSemSair) {
            int resposta = JOptionPane.showOptionDialog(this,
                    """
                    Deseja fechar esta janela?

                    O resultado atual será fechado. Relatórios que ainda não
                    foram exportados serão perdidos.
                    """,
                    "Confirmar fechamento", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE, null,
                    new Object[]{"Fechar", "Cancelar"}, "Cancelar");
            if (resposta != JOptionPane.YES_OPTION) {
                return;
            }
            if (trabalhoAtual != null) {
                trabalhoAtual.cancel(true);
                trabalhoAtual = null;
            }
            dispose();
            return;
        }
        String mensagem;
        int tipo;
        if (trabalhoAtual != null) {
            mensagem = """
                    Há uma comparação em andamento.

                    Se sair agora, o processamento será interrompido e o resultado
                    não será exibido.

                    Deseja realmente sair?
                    """;
            tipo = JOptionPane.WARNING_MESSAGE;
        } else if (comparacaoAtual != null || baseCongelada != null) {
            mensagem = """
                    Há um resultado de comparação aberto.

                    Se sair agora, o resultado será fechado. Relatórios que ainda
                    não foram exportados serão perdidos.

                    Deseja realmente sair?
                    """;
            tipo = JOptionPane.WARNING_MESSAGE;
        } else {
            mensagem = "   Deseja realmente fechar?";
            tipo = JOptionPane.QUESTION_MESSAGE;
        }

        int resposta = JOptionPane.showOptionDialog(this, mensagem, "Confirmar saída",
                JOptionPane.YES_NO_OPTION, tipo, null,
                new Object[]{"Sair", "Cancelar"}, "Cancelar");
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }

        if (trabalhoAtual != null) {
            trabalhoAtual.cancel(true);
            trabalhoAtual = null;
        }
        dispose();
        System.exit(0);
    }

    private void limparResultado() {
        comparacaoAtual = null;
        resultadoAtual = null;
        exibindoCongelado = false;
        atualizandoSeletor = true;
        comboAbasResultado.removeAllItems();
        atualizandoSeletor = false;
        painelSeletorAba.setVisible(false);
        botaoAbaAnterior.setEnabled(false);
        botaoAbaProximo.setEnabled(false);
        rotuloStatus.setToolTipText(null);
        botaoExportar.setEnabled(false);
        botaoCongelar.setEnabled(false);
        if (menuExportar != null) {
            menuExportar.setEnabled(false);
        }
        rotuloDetalhes.setText("As colunas de nomes são detectadas automaticamente.");
        rotuloDetalhes.setToolTipText(null);
        abas.removeAll();
        abas.addTab("Resultado", criarPainelInstrucoes());
        setTitle(TITULO);
    }

    private void instalarArrastarArquivo(JTextField campo, JComboBox<String> tipo) {
        campo.setToolTipText("Você também pode arrastar o arquivo para este campo.");
        campo.setTransferHandler(new javax.swing.TransferHandler() {
            @Override
            public boolean canImport(TransferSupport suporte) {
                return suporte.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
            }

            @Override
            @SuppressWarnings("unchecked")
            public boolean importData(TransferSupport suporte) {
                if (!canImport(suporte)) {
                    return false;
                }
                try {
                    List<File> arquivos = (List<File>) suporte.getTransferable()
                            .getTransferData(DataFlavor.javaFileListFlavor);
                    if (arquivos == null || arquivos.isEmpty()) {
                        return false;
                    }
                    File arquivo = arquivos.get(0);
                    campo.setText(arquivo.getAbsolutePath());
                    ajustarTipoPelaExtensao(tipo, arquivo.toPath());
                    if (campo == campoArquivo1) {
                        atualizarSeletorAba1();
                    } else if (campo == campoArquivo2) {
                        atualizarSeletorAba2();
                    }
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }
        });
    }

    private void mostrarComoFunciona() {
        new DialogoComoFunciona(this).setVisible(true);
    }

    private void mostrarSobre() {
        mostrarSobre(this);
    }

    /** Mostra o diálogo Sobre na janela informada (tela inicial ou comparação). */
    static void mostrarSobre(Window dono) {
        JPanel conteudo = new JPanel();
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));
        conteudo.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        JLabel titulo = new JLabel("Comparador de Dados v2.0"); /*totinnnnnnhoooooooooooooooooo*/
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 15f));
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desenvolvedor = new JLabel("Desenvolvido por: Paulo Felipe =)");
        desenvolvedor.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tecnologias = new JLabel("<html>Tecnologias utilizadas: Java 21 + Swing,<br>"
                + "Apache POI e Apache Commons CSV.</html>");
        tecnologias.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel copyright = new JLabel("© 2026");
        copyright.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton linkedin = new JButton("LinkedIn", criarIconeLinkedIn(20));
        linkedin.setToolTipText("Abrir meu perfil no LinkedIn");
        linkedin.setForeground(new Color(10, 102, 194));
        linkedin.setFocusable(false);
        linkedin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        linkedin.addActionListener(evento -> abrirLinkedIn(dono));

        JButton github = new JButton("GitHub", carregarIcone("/icones/github.png", 20));
        github.setToolTipText("Abrir meu perfil no GitHub");
        github.setForeground(new Color(36, 41, 47));
        github.setFocusable(false);
        github.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        github.addActionListener(evento -> abrirGitHub(dono));

        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        rodape.setOpaque(false);
        rodape.setAlignmentX(Component.LEFT_ALIGNMENT);
        rodape.add(linkedin);
        rodape.add(Box.createHorizontalStrut(8));
        rodape.add(github);

        conteudo.add(titulo);
        conteudo.add(Box.createVerticalStrut(8));
        conteudo.add(desenvolvedor);
        conteudo.add(Box.createVerticalStrut(4));
        conteudo.add(tecnologias);
        conteudo.add(Box.createVerticalStrut(4));
        conteudo.add(copyright);
        conteudo.add(Box.createVerticalStrut(12));
        conteudo.add(rodape);

        JOptionPane.showMessageDialog(dono, conteudo, "Sobre", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Carrega a logo oficial do LinkedIn em {@code /icones/linkedin.png}, preservando
     * a proporção. Se o recurso não existir, usa o ícone desenhado como fallback.
     */
    private static Icon criarIconeLinkedIn(int tamanho) {
        Icon icone = carregarIcone("/icones/linkedin.png", tamanho);
        return icone != null ? icone : new IconeLinkedIn(tamanho);
    }

    /**
     * Carrega e redimensiona um ícone do classpath, preservando a proporção.
     * Retorna {@code null} se o recurso não existir ou não puder ser lido.
     */
    private static Icon carregarIcone(String recurso, int tamanho) {
        try (InputStream entrada = JanelaComparador.class.getResourceAsStream(recurso)) {
            if (entrada == null) {
                return null;
            }
            BufferedImage logo = ImageIO.read(entrada);
            if (logo == null) {
                return null;
            }
            double escala = Math.min((double) tamanho / logo.getWidth(),
                    (double) tamanho / logo.getHeight());
            int largura = Math.max(1, (int) Math.round(logo.getWidth() * escala));
            int altura = Math.max(1, (int) Math.round(logo.getHeight() * escala));
            BufferedImage redimensionada = new BufferedImage(tamanho, tamanho,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D desenho = redimensionada.createGraphics();
            desenho.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            desenho.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            desenho.drawImage(logo, (tamanho - largura) / 2, (tamanho - altura) / 2,
                    largura, altura, null);
            desenho.dispose();
            return new ImageIcon(redimensionada);
        } catch (IOException ignorado) {
            return null;
        }
    }

    private static void abrirLinkedIn(Window dono) {
        abrirLinkSeguro(dono, LINKEDIN_URL, "LinkedIn", "linkedin.com");
    }

    private static void abrirGitHub(Window dono) {
        abrirLinkSeguro(dono, GITHUB_URL, "GitHub", "github.com");
    }

    /**
     * Abre um link externo somente quando ele usa https e pertence ao domínio
     * esperado, evitando que uma configuração alterada abra outro endereço.
     */
    private static void abrirLinkSeguro(Window dono, String url, String nome, String dominio) {
        if (!Desktop.isDesktopSupported()
                || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            JOptionPane.showMessageDialog(dono, "Abra o link no navegador:\n" + url,
                    nome, JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (!linkSeguro(url, dominio)) {
            JOptionPane.showMessageDialog(dono,
                    "O link do " + nome + " configurado não é um endereço https://*."
                            + dominio + " válido.",
                    nome, JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Desktop.getDesktop().browse(URI.create(url));
        } catch (IOException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(dono,
                    "Não foi possível abrir o " + nome + ".\n" + e.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Verifica se o link usa https e pertence ao domínio informado ou a um subdomínio. */
    static boolean linkSeguro(String url, String dominio) {
        if (url == null || dominio == null || dominio.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(url);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            String alvo = dominio.toLowerCase(Locale.ROOT);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && (host.equals(alvo) || host.endsWith("." + alvo));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void aviso(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    private void erro(String titulo, String detalhe) {
        JOptionPane.showMessageDialog(this, detalhe == null ? titulo : detalhe,
                titulo, JOptionPane.ERROR_MESSAGE);
    }

    private static String vazioParaNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private static String linhas(List<Integer> linhas) {
        StringBuilder texto = new StringBuilder();
        for (Integer linha : linhas) {
            if (!texto.isEmpty()) {
                texto.append(", ");
            }
            texto.append(linha);
        }
        return texto.toString();
    }

    private static String formatarPercentual(double valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(PT_BR);
        formato.setMinimumFractionDigits(1);
        formato.setMaximumFractionDigits(1);
        return formato.format(valor * 100.0) + "%";
    }

    /** Seletor de abas com botões de navegação (anterior/próximo). */
    private static final class SeletorAba extends JPanel {

        private final JComboBox<String> combo = new JComboBox<>();
        private final JButton anterior = new JButton("<");
        private final JButton proximo = new JButton(">");

        private SeletorAba(String rotulo) {
            super(new BorderLayout(4, 0));
            setOpaque(false);
            add(new JLabel(rotulo), BorderLayout.WEST);

            int altura = combo.getPreferredSize().height;
            combo.setPreferredSize(new Dimension(170, altura));
            combo.setMinimumSize(new Dimension(70, altura));
            combo.setToolTipText("Abas da planilha. Use < e > para navegar.");
            add(combo, BorderLayout.CENTER);

            configurarSeta(anterior, "Aba anterior");
            configurarSeta(proximo, "Próxima aba");
            anterior.addActionListener(evento -> navegar(-1));
            proximo.addActionListener(evento -> navegar(1));

            JPanel setas = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
            setas.setOpaque(false);
            setas.add(anterior);
            setas.add(proximo);
            add(setas, BorderLayout.EAST);

            int alturaLinha = Math.max(altura,
                    Math.max(anterior.getPreferredSize().height, proximo.getPreferredSize().height));
            setPreferredSize(new Dimension(300, alturaLinha));
            setMinimumSize(new Dimension(220, alturaLinha));
            setHabilitado(false);
        }

        private static void configurarSeta(JButton botao, String dica) {
            botao.setMargin(new Insets(0, 6, 0, 6));
            botao.setFocusable(false);
            botao.setToolTipText(dica);
        }

        /** Recarrega a lista de abas do arquivo atual, preservando a seleção quando possível. */
        private void atualizar(Path arquivo, TipoArquivo tipo, boolean habilitado) {
            Object selecionado = combo.getSelectedItem();
            combo.removeAllItems();
            combo.addItem(PRIMEIRA_ABA);

            String erro = null;
            if (tipo == TipoArquivo.XLSX && arquivo != null && Files.isRegularFile(arquivo)) {
                try {
                    for (String nome : LeitorXlsx.listarAbas(arquivo)) {
                        combo.addItem(nome);
                    }
                } catch (LeituraException e) {
                    erro = e.getMessage();
                }
            }

            if (selecionado != null && combo.getItemCount() > 1) {
                for (int i = 1; i < combo.getItemCount(); i++) {
                    if (combo.getItemAt(i).equals(selecionado)) {
                        combo.setSelectedIndex(i);
                        break;
                    }
                }
            }
            if (combo.getSelectedIndex() < 0) {
                combo.setSelectedIndex(0);
            }

            combo.setToolTipText(erro == null
                    ? "Abas da planilha. Use < e > para navegar."
                    : "Não foi possível listar as abas: " + erro);
            setHabilitado(habilitado && tipo == TipoArquivo.XLSX && combo.getItemCount() > 1);
        }

        private void setHabilitado(boolean habilitado) {
            combo.setEnabled(habilitado);
            anterior.setEnabled(habilitado);
            proximo.setEnabled(habilitado);
        }

        /** Aba escolhida; {@code null} representa a primeira aba (ou arquivo CSV). */
        private String abaSelecionada() {
            if (!combo.isEnabled()) {
                return null;
            }
            Object item = combo.getSelectedItem();
            return item == null || PRIMEIRA_ABA.equals(item) ? null : item.toString();
        }

        private void navegar(int delta) {
            if (!combo.isEnabled() || combo.getItemCount() <= 1) {
                return;
            }
            int indice = Math.floorMod(combo.getSelectedIndex() + delta, combo.getItemCount());
            combo.setSelectedIndex(indice);
        }
    }

    /** Ícone 18x18 com a marca do LinkedIn (quadrado azul e "in" branco). */
    private static final class IconeLinkedIn implements Icon {

        private static final Color AZUL = new Color(10, 102, 194);
        private final int tamanho;

        private IconeLinkedIn(int tamanho) {
            this.tamanho = tamanho;
        }

        @Override
        public void paintIcon(Component componente, Graphics desenho, int x, int y) {
            Graphics2D g = (Graphics2D) desenho.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(AZUL);
            g.fillRoundRect(x, y, tamanho, tamanho, 5, 5);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, Math.max(9, tamanho - 8)));
            FontMetrics medidas = g.getFontMetrics();
            String texto = "in";
            int textoX = x + (tamanho - medidas.stringWidth(texto)) / 2;
            int textoY = y + (tamanho - medidas.getHeight()) / 2 + medidas.getAscent();
            g.drawString(texto, textoX, textoY);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return tamanho;
        }

        @Override
        public int getIconHeight() {
            return tamanho;
        }
    }

    /**
     * Valor da coluna Exames do Consolidado: mantém, para cada exame, os
     * arquivos de origem. O texto continua igual ao da versão anterior para
     * filtros, ordenação e exportação.
     */
    private record ExamesConsolidados(List<ConsolidadoNomes.Exame> exames,
                                      List<String> origens) {

        private ExamesConsolidados {
            exames = List.copyOf(exames);
            origens = List.copyOf(origens);
        }

        @Override
        public String toString() {
            if (exames.isEmpty()) {
                return "—";
            }
            List<String> textos = new ArrayList<>(exames.size());
            for (ConsolidadoNomes.Exame exame : exames) {
                textos.add(exame.texto());
            }
            return String.join("\n", textos);
        }

        private String descricao() {
            if (exames.isEmpty()) {
                return "Nenhum exame.";
            }
            StringBuilder html = new StringBuilder("<html><b>Origem dos exames</b>");
            for (ConsolidadoNomes.Exame exame : exames) {
                html.append("<br>").append(escaparHtml(exame.texto())).append(": ");
                if (exame.origens().isEmpty()) {
                    html.append("origem não informada");
                    continue;
                }
                List<String> nomes = new ArrayList<>(exame.origens().size());
                for (int origem : exame.origens()) {
                    nomes.add(origem >= 0 && origem < origens.size()
                            ? origens.get(origem)
                            : "arquivo " + (origem + 1));
                }
                html.append(escaparHtml(String.join(", ", nomes)));
            }
            return html.append("</html>").toString();
        }
    }

    /**
     * Renderer da coluna Exames: mostra cada exame em uma linha, como no Excel.
     * No Consolidado, cada exame recebe a cor do arquivo de origem.
     */
    private static final class ExamesRenderer extends JLabel implements TableCellRenderer {

        private ExamesRenderer() {
            setOpaque(true);
            setVerticalAlignment(SwingConstants.TOP);
            setVerticalTextPosition(SwingConstants.TOP);
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor,
                                                       boolean selecionado, boolean comFoco,
                                                       int linha, int coluna) {
            setFont(tabela.getFont());
            setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
            setBackground(selecionado ? tabela.getSelectionBackground()
                    : (linha % 2 == 0 ? Color.WHITE : new Color(249, 250, 251)));
            Color padrao = selecionado ? tabela.getSelectionForeground() : tabela.getForeground();
            setForeground(padrao);

            if (valor instanceof ExamesConsolidados exames) {
                setText(htmlExames(exames, selecionado ? padrao : null));
            } else {
                String texto = valor == null ? "" : valor.toString();
                setText(htmlTexto(texto, padrao));
            }
            return this;
        }

        private static String htmlExames(ExamesConsolidados celula, Color corSelecao) {
            if (celula.exames().isEmpty()) {
                return htmlTexto("—", corSelecao == null ? TEXTO_SUAVE : corSelecao);
            }
            StringBuilder html = new StringBuilder("<html>");
            for (int i = 0; i < celula.exames().size(); i++) {
                if (i > 0) {
                    html.append("<br>");
                }
                ConsolidadoNomes.Exame exame = celula.exames().get(i);
                Color cor = CoresExames.doExame(exame);
                html.append("<span style='background-color:").append(corHex(cor))
                        .append("; color:").append(corHex(CoresExames.doTexto(cor))).append("'>&nbsp;")
                        .append(htmlSemQuebra(exame.texto())).append("&nbsp;</span>");
            }
            return html.append("</html>").toString();
        }

        private static String htmlTexto(String texto, Color cor) {
            StringBuilder html = new StringBuilder("<html><font color='")
                    .append(corHex(cor)).append("'>");
            String[] linhas = texto.split("\n", -1);
            for (int i = 0; i < linhas.length; i++) {
                if (i > 0) {
                    html.append("<br>");
                }
                html.append(htmlSemQuebra(linhas[i]));
            }
            return html.append("</font></html>").toString();
        }

        /** Escapa o texto e evita que um exame seja quebrado no meio. */
        private static String htmlSemQuebra(String texto) {
            return escaparHtml(texto).replace(" ", "&nbsp;");
        }
    }

    /**
     * Renderer da coluna Situação: quebra o texto em duas linhas para exibir o motivo
     * completo sem alargar demais a tabela.
     */
    private static final class SituacaoRenderer extends javax.swing.JTextArea
            implements TableCellRenderer {

        private SituacaoRenderer() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setEditable(false);
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor,
                                                       boolean selecionado, boolean comFoco,
                                                       int linha, int coluna) {
            setText(valor == null ? "" : valor.toString());
            setFont(tabela.getFont().deriveFont(
                    (float) Math.max(11, tabela.getFont().getSize() - 1)));
            setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            setBackground(selecionado ? tabela.getSelectionBackground()
                    : (linha % 2 == 0 ? Color.WHITE : new Color(249, 250, 251)));
            setForeground(selecionado ? tabela.getSelectionForeground() : tabela.getForeground());
            return this;
        }
    }

    /** Renderer com espaçamento interno e linhas zebradas para facilitar a leitura. */
    private static final class CelulaRenderer extends javax.swing.table.DefaultTableCellRenderer {
        private CelulaRenderer(int alinhamento) {
            setHorizontalAlignment(alinhamento);
        }

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionado,
                                                       boolean comFoco, int linha, int coluna) {
            Component componente = super.getTableCellRendererComponent(
                    tabela, valor, selecionado, comFoco, linha, coluna);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            if (!selecionado) {
                setBackground(linha % 2 == 0 ? Color.WHITE : new Color(249, 250, 251));
            }
            return componente;
        }
    }
}
