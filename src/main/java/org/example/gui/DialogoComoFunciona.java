package org.example.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextPane;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Window;

/**
 * Janela de ajuda "Como funciona", organizada em abas.
 */
public final class DialogoComoFunciona extends JDialog {

    private static final Color TEXTO = new Color(31, 35, 40);
    private static final Color TEXTO_SUAVE = new Color(87, 96, 106);

    public DialogoComoFunciona(Window dono) {
        super(dono, "Como funciona", ModalityType.APPLICATION_MODAL);
        montarInterface();
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(820, 620);
        setMinimumSize(new Dimension(680, 460));
        setLocationRelativeTo(dono);
    }

    private void montarInterface() {
        JPanel raiz = new JPanel(new BorderLayout(0, 10));
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));

        JLabel titulo = new JLabel("Como funciona o Comparador de Dados");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 16f));

        JLabel subtitulo = new JLabel(
                "Guia rápido das funções de comparação, resultados e conversão de PDF.");
        subtitulo.setForeground(TEXTO_SUAVE);

        JPanel cabecalho = new JPanel();
        cabecalho.setLayout(new javax.swing.BoxLayout(cabecalho, javax.swing.BoxLayout.Y_AXIS));
        cabecalho.add(titulo);
        cabecalho.add(javax.swing.Box.createVerticalStrut(3));
        cabecalho.add(subtitulo);
        raiz.add(cabecalho, BorderLayout.NORTH);

        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Comparação", criarAba(conteudoComparacao()));
        abas.addTab("Resultados", criarAba(conteudoResultados()));
        abas.addTab("Congelar / 3 arquivos", criarAba(conteudoCongelado()));
        abas.addTab("PDF → XLSX", criarAba(conteudoPdf()));
        raiz.add(abas, BorderLayout.CENTER);

        JButton fechar = new JButton("Fechar");
        fechar.addActionListener(evento -> dispose());
        getRootPane().setDefaultButton(fechar);
        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rodape.add(fechar);
        raiz.add(rodape, BorderLayout.SOUTH);

        add(raiz);
    }

    private static JScrollPane criarAba(String html) {
        JTextPane texto = new JTextPane();
        texto.setContentType("text/html");
        texto.setEditable(false);
        texto.setBackground(Color.WHITE);
        texto.setForeground(TEXTO);
        texto.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        texto.setText(html);
        texto.setCaretPosition(0);
        texto.setMargin(new Insets(14, 16, 16, 16));

        JScrollPane rolagem = new JScrollPane(texto);
        rolagem.setBorder(BorderFactory.createLineBorder(new Color(208, 215, 222)));
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        return rolagem;
    }

    private static String html(String corpo) {
        return "<html><body style=\"font-family: Segoe UI, Arial, sans-serif; "
                + "font-size: 11px; color: #1f2328;\">"
                + corpo
                + "</body></html>";
    }

    private static String conteudoComparacao() {
        return html("""
                <h2>Comparar arquivos</h2>
                <p>O programa compara nomes de pacientes ou registros entre arquivos CSV e XLSX.</p>

                <h3>1. Escolha os arquivos</h3>
                <p>Selecione dois arquivos CSV, duas planilhas XLSX ou um de cada tipo.
                Você também pode arrastar os arquivos para os campos.</p>

                <h3>2. Confira o tipo, a aba e a coluna de nomes</h3>
                <p>O tipo é identificado pela extensão, mas pode ser escolhido manualmente.
                Em planilhas, escolha uma aba ou marque <b>Comparar todas as abas</b>.
                O programa tenta encontrar a coluna de nomes automaticamente; se necessário,
                informe o nome ou o número da coluna, começando em 1.</p>

                <h3>3. Clique em Comparar</h3>
                <p>Os nomes são comparados sem acentos, sem diferença de maiúsculas/minúsculas
                e sem espaços extras. Nomes parecidos, como erros de digitação ou sobrenomes
                adicionais, aparecem na aba <b>Semelhantes</b>.</p>

                <h3>Opções avançadas</h3>
                <p><b>Semelhança de nomes (%)</b> controla o quanto dois nomes podem diferir para
                serem sugeridos como a mesma pessoa (padrão: 88%).<br>
                <b>Semelhança de exames (%)</b> controla a tolerância entre descrições de exames
                (padrão: 80%).</p>

                <h3>Dicas</h3>
                <ul>
                <li>Use a coluna de data quando os arquivos tiverem datas de atendimento.</li>
                <li>Se a planilha tiver várias abas, compare todas para não deixar dados de fora.</li>
                <li>Arquivos com colunas de paciente, exame e convênio permitem a conferência de exames.</li>
                </ul>
                """);
    }

    private static String conteudoResultados() {
        return html("""
                <h2>Resultado e filtros</h2>
                <p>O resumo no topo mostra as principais contagens. As abas detalham cada categoria:</p>
                <ul>
                <li><b>Iguais:</b> nomes encontrados nos dois lados, com exames e convênios.</li>
                <li><b>Conferência de exames:</b> indica se o exame consta nos dois arquivos e o motivo.</li>
                <li><b>Somente no arquivo 1/2:</b> registros exclusivos de cada lado.</li>
                <li><b>Semelhantes:</b> nomes parecidos que podem ser a mesma pessoa.</li>
                <li><b>Duplicados:</b> registros repetidos dentro do mesmo arquivo.</li>
                </ul>

                <h3>Filtrar</h3>
                <p>Cada aba tem a barra <b>Filtrar</b>. Digite parte do texto e escolha
                <b>Todas as colunas</b> ou uma coluna específica. O atalho é <b>Ctrl+F</b>.</p>
                <ul>
                <li>Use o botão <b>+</b> para criar outra caixa de pesquisa; os filtros são
                combinados com <b>E</b>.</li>
                <li>Use <b>Limpar</b> para remover todos os filtros da aba.</li>
                <li>Se as caixas não couberem na janela, use a barra de rolagem horizontal.</li>
                </ul>

                <h3>Coluna de data</h3>
                <p>Quando os arquivos têm uma coluna de data, ela aparece na última coluna das abas.
                Datas iguais são mostradas uma vez; datas diferentes aparecem separadas por
                <b>/</b>.</p>

                <h3>Exportar o relatório</h3>
                <p>Use <b>Exportar relatório...</b> ou <b>Ctrl+E</b>. Na janela, escolha a
                comparação e as abas que serão incluídas. O relatório pode ser salvo em:</p>
                <ul>
                <li><b>XLSX:</b> uma planilha por aba;</li>
                <li><b>HTML:</b> visualização no navegador;</li>
                <li><b>CSV:</b> dados para outra ferramenta;</li>
                <li><b>TXT:</b> relatório em texto.</li>
                </ul>

                <h3>Atalhos</h3>
                <ul>
                <li><b>Ctrl+F</b> — focar o filtro da aba atual.</li>
                <li><b>Ctrl+E</b> — exportar o relatório.</li>
                <li><b>Ctrl+O</b> — escolher o arquivo 1.</li>
                <li><b>Ctrl+Shift+O</b> — escolher o arquivo 2.</li>
                <li><b>Ctrl+Q</b> — sair do programa.</li>
                </ul>
                """);
    }

    private static String conteudoCongelado() {
        return html("""
                <h2>Congelar resultado e comparar um terceiro arquivo</h2>
                <p>Depois de comparar dois arquivos, clique em <b>Congelar resultado</b>. O programa
                cria o <b>Resultado anterior</b>, que reúne os registros dos dois arquivos.</p>

                <h3>Comparar novo arquivo</h3>
                <ol>
                <li>Clique em <b>Comparar novo arquivo...</b>.</li>
                <li>Escolha o terceiro arquivo (CSV ou XLSX).</li>
                <li>O resultado mostra o <b>Resultado anterior</b> de um lado e o novo arquivo do outro.</li>
                </ol>

                <h3>Abas especiais</h3>
                <ul>
                <li><b>Resultado final:</b> reúne tudo que precisa de conferência, com o motivo
                (exames, convênios, grafia, registros ausentes, semelhantes e duplicados).</li>
                <li><b>Consolidado:</b> junta os dados de todos os arquivos por paciente.
                Os exames aparecem um por linha; os convênios e as datas ficam em colunas separadas
                por arquivo.</li>
                <li><b>Resultado final:</b> mostra conciliados, divergentes, ausentes, semelhantes
                e duplicados. Nessa visão, <b>SUS CONTRATO</b> é equivalente a <b>SUS</b>.</li>
                <li><b>Só no Resultado anterior:</b> registros que existiam antes e não estão no novo arquivo.</li>
                <li><b>Só no nome do arquivo:</b> registros novos que não estavam no resultado anterior.</li>
                </ul>

                <h3>Outras ações</h3>
                <ul>
                <li><b>Congelar resultado</b> novamente inclui os arquivos já comparados.</li>
                <li><b>Remover comparação</b> remove a comparação selecionada; se for a última,
                o congelamento é descartado.</li>
                <li><b>Descongelar</b> descarta o resultado anterior.</li>
                <li>O relatório exportado permite escolher a comparação e as abas na janela de
                exportação.</li>
                </ul>

                <p><b>Dica:</b> se um dos arquivos não tiver coluna de exame ou de convênio, esse
                campo não é comparado e não gera falsas diferenças em todos os registros.</p>
                """);
    }

    private static String conteudoPdf() {
        return html("""
                <h2>Converter PDF em XLSX</h2>
                <p>Use o menu <b>Ferramentas → Converter PDF em XLSX...</b>.</p>

                <h3>Passo a passo</h3>
                <ol>
                <li>Escolha o arquivo <b>PDF</b>.</li>
                <li>Confira o nome do arquivo <b>XLSX</b> de saída; ele é sugerido automaticamente.</li>
                <li>Clique em <b>Converter</b>.</li>
                <li>Ao terminar, o programa pergunta se deseja abrir o XLSX gerado.</li>
                </ol>

                <h3>O que é gerado</h3>
                <ul>
                <li><b>PDFs com texto ou tabelas:</b> as páginas são reunidas na aba <b>Dados</b>.
                Cabeçalhos repetidos são removidos, a primeira linha é destacada e o cabeçalho
                fica congelado.</li>
                <li><b>Relatórios SUS/Rx:</b> quando o cabeçalho é reconhecido, é criada a aba
                <b>Atendimentos</b> com as colunas Paciente, Exame, Convenio, Data,
                CodigoPaciente, CodigoExame, Quantidade e Pagina. A detecção é automática.</li>
                <li><b>PDFs escaneados:</b> são processados com OCR (Tesseract, português e inglês).
                Se o OCR reconhecer uma tabela, os dados são separados em colunas; caso contrário,
                o texto vai para a aba Dados.</li>
                </ul>

                <h3>Depois de converter</h3>
                <p>Use o XLSX gerado no comparador como arquivo 1, arquivo 2 ou como o novo arquivo
                do resultado congelado. As colunas Paciente, Exame e Convenio são reconhecidas
                automaticamente.</p>

                <h3>Limitações e cuidados</h3>
                <ul>
                <li>PDFs protegidos por senha não podem ser convertidos.</li>
                <li>O OCR pode demorar e introduzir pequenos erros de reconhecimento; revise o XLSX.</li>
                <li>Tabelas sem linhas, células mescladas ou layouts complexos podem precisar de
                ajuste manual na planilha gerada.</li>
                <li>O exemplo do projeto fica em <b>dados/tabela-exemplo.pdf</b>.</li>
                </ul>
                """);
    }
}
