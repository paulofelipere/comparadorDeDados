package org.example.gui;

import org.example.pdf.ConversorPdfXlsx;
import org.example.pdf.ResultadoConversao;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Janela para converter um PDF em XLSX.
 */
public final class DialogoConversaoPdf extends JDialog {

    private final JTextField campoPdf = new JTextField();
    private final JTextField campoSaida = new JTextField();
    private final JButton botaoProcurarPdf = new JButton("Procurar...");
    private final JButton botaoSalvarComo = new JButton("Salvar como...");
    private final JButton botaoConverter = new JButton("Converter");
    private final JButton botaoFechar = new JButton("Fechar");
    private final JLabel rotuloStatus = new JLabel("Selecione um arquivo PDF.");
    private final JProgressBar progresso = new JProgressBar();

    private Path ultimoDiretorio;
    private SwingWorker<ResultadoConversao, Void> trabalho;

    public DialogoConversaoPdf(Window dono) {
        super(dono, "Converter PDF em XLSX", ModalityType.APPLICATION_MODAL);
        this.ultimoDiretorio = diretorioInicial();
        montarInterface();
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(700, 250);
        setResizable(false);
        setLocationRelativeTo(dono);
    }

    private static Path diretorioInicial() {
        Path dados = Path.of("dados");
        return Files.isDirectory(dados)
                ? dados.toAbsolutePath()
                : Path.of(System.getProperty("user.home"));
    }

    private void montarInterface() {
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));

        JPanel formulario = new JPanel(new GridBagLayout());
        GridBagConstraints restricoes = new GridBagConstraints();
        restricoes.insets = new Insets(5, 4, 5, 4);
        restricoes.anchor = GridBagConstraints.WEST;
        restricoes.fill = GridBagConstraints.HORIZONTAL;

        restricoes.gridy = 0;
        restricoes.gridx = 0;
        restricoes.weightx = 0;
        formulario.add(new JLabel("Arquivo PDF:"), restricoes);
        restricoes.gridx = 1;
        restricoes.weightx = 1;
        formulario.add(campoPdf, restricoes);
        restricoes.gridx = 2;
        restricoes.weightx = 0;
        botaoProcurarPdf.addActionListener(evento -> escolherPdf());
        formulario.add(botaoProcurarPdf, restricoes);

        restricoes.gridy = 1;
        restricoes.gridx = 0;
        restricoes.weightx = 0;
        formulario.add(new JLabel("Salvar XLSX:"), restricoes);
        restricoes.gridx = 1;
        restricoes.weightx = 1;
        formulario.add(campoSaida, restricoes);
        restricoes.gridx = 2;
        restricoes.weightx = 0;
        botaoSalvarComo.addActionListener(evento -> escolherSaida());
        formulario.add(botaoSalvarComo, restricoes);

        JLabel dica = new JLabel("");
        dica.setForeground(new java.awt.Color(87, 96, 106));
        dica.setFont(dica.getFont().deriveFont(11f));
        restricoes.gridy = 2;
        restricoes.gridx = 0;
        restricoes.gridwidth = 3;
        restricoes.weightx = 1;
        formulario.add(dica, restricoes);
        restricoes.gridwidth = 1;

        JPanel status = new JPanel(new BorderLayout(0, 6));
        rotuloStatus.setFont(rotuloStatus.getFont().deriveFont(11f));
        rotuloStatus.setForeground(new java.awt.Color(87, 96, 106));
        status.add(rotuloStatus, BorderLayout.NORTH);
        progresso.setIndeterminate(true);
        progresso.setVisible(false);
        status.add(progresso, BorderLayout.SOUTH);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(botaoConverter);
        botoes.add(botaoFechar);

        raiz.add(formulario, BorderLayout.NORTH);
        raiz.add(status, BorderLayout.CENTER);
        raiz.add(botoes, BorderLayout.SOUTH);
        setContentPane(raiz);

        botaoConverter.setFont(botaoConverter.getFont().deriveFont(Font.BOLD));
        getRootPane().setDefaultButton(botaoConverter);
        botaoConverter.addActionListener(evento -> converter());
        botaoFechar.addActionListener(evento -> dispose());
    }

    private void escolherPdf() {
        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle("Selecionar arquivo PDF");
        seletor.setFileFilter(new FileNameExtensionFilter("Arquivos PDF (*.pdf)", "pdf"));
        seletor.setCurrentDirectory(ultimoDiretorio.toFile());
        if (seletor.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File arquivo = seletor.getSelectedFile();
        ultimoDiretorio = arquivo.getParentFile() == null
                ? ultimoDiretorio
                : arquivo.getParentFile().toPath();
        Path pdf = arquivo.toPath().toAbsolutePath();
        campoPdf.setText(pdf.toString());
        campoSaida.setText(ConversorPdfXlsx.saidaPadrao(pdf).toString());
        rotuloStatus.setText("Pronto para converter.");
    }

    private void escolherSaida() {
        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle("Salvar planilha como");
        seletor.setFileFilter(new FileNameExtensionFilter("Planilha Excel (*.xlsx)", "xlsx"));
        Path pdf = caminho(campoPdf.getText());
        File inicial = pdf == null ? new File("saida.xlsx")
                : ConversorPdfXlsx.saidaPadrao(pdf).toFile();
        seletor.setSelectedFile(inicial);
        seletor.setCurrentDirectory(ultimoDiretorio.toFile());
        if (seletor.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path saida = seletor.getSelectedFile().toPath();
        if (!saida.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            saida = Path.of(saida.toString() + ".xlsx");
        }
        campoSaida.setText(saida.toAbsolutePath().toString());
        if (saida.getParent() != null) {
            ultimoDiretorio = saida.getParent();
        }
    }

    private void converter() {
        Path pdf = caminho(campoPdf.getText());
        if (pdf == null || !Files.isRegularFile(pdf)) {
            aviso("Selecione um arquivo PDF existente.");
            return;
        }

        Path saida = caminho(campoSaida.getText());
        if (saida == null) {
            saida = ConversorPdfXlsx.saidaPadrao(pdf);
            campoSaida.setText(saida.toAbsolutePath().toString());
        }
        if (!saida.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            saida = Path.of(saida.toString() + ".xlsx");
            campoSaida.setText(saida.toAbsolutePath().toString());
        }
        if (Files.exists(saida)) {
            int resposta = JOptionPane.showConfirmDialog(this,
                    "O arquivo de saída já existe. Deseja substituí-lo?\n\n" + saida.toAbsolutePath(),
                    "Confirmar substituição", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (resposta != JOptionPane.YES_OPTION) {
                return;
            }
        }

        Path saidaFinal = saida;
        iniciarConversao();
        trabalho = new SwingWorker<>() {
            @Override
            protected ResultadoConversao doInBackground() {
                return ConversorPdfXlsx.converter(pdf, saidaFinal);
            }

            @Override
            protected void done() {
                finalizarConversao();
                try {
                    ResultadoConversao resultado = get();
                    rotuloStatus.setText("Conversão concluída.");
                    int resposta = JOptionPane.showConfirmDialog(DialogoConversaoPdf.this,
                            "Conversão concluída:\n\n" + resultado.arquivoXlsx().toAbsolutePath()
                                    + "\n\nPáginas: " + resultado.paginas()
                                    + " | Abas: " + resultado.abas()
                                    + " | Linhas: " + resultado.linhas()
                                    + "\n\nDeseja abrir a planilha agora?",
                            "Conversão concluída", JOptionPane.YES_NO_OPTION,
                            JOptionPane.INFORMATION_MESSAGE);
                    if (resposta == JOptionPane.YES_OPTION) {
                        abrirArquivo(resultado.arquivoXlsx());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    erro("A conversão foi interrompida.");
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause() == null ? e : e.getCause();
                    erro(causa.getMessage() == null ? "Falha ao converter o PDF." : causa.getMessage());
                } finally {
                    trabalho = null;
                }
            }
        };
        trabalho.execute();
    }

    private void iniciarConversao() {
        botaoConverter.setEnabled(false);
        botaoProcurarPdf.setEnabled(false);
        botaoSalvarComo.setEnabled(false);
        botaoFechar.setEnabled(false);
        campoPdf.setEnabled(false);
        campoSaida.setEnabled(false);
        rotuloStatus.setText("Convertendo...");
        progresso.setVisible(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
    }

    private void finalizarConversao() {
        botaoConverter.setEnabled(true);
        botaoProcurarPdf.setEnabled(true);
        botaoSalvarComo.setEnabled(true);
        botaoFechar.setEnabled(true);
        campoPdf.setEnabled(true);
        campoSaida.setEnabled(true);
        progresso.setVisible(false);
        setCursor(Cursor.getDefaultCursor());
    }

    private void abrirArquivo(Path arquivo) {
        try {
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(arquivo.toFile());
            }
        } catch (IOException e) {
            erro("Não foi possível abrir o arquivo: " + e.getMessage());
        }
    }

    private void aviso(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    private void erro(String mensagem) {
        rotuloStatus.setText("Erro na conversão.");
        JOptionPane.showMessageDialog(this, mensagem, "Erro", JOptionPane.ERROR_MESSAGE);
    }

    private static Path caminho(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return Path.of(texto.strip());
        } catch (InvalidPathException e) {
            return null;
        }
    }
}
