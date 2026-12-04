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
        abas.addTab("Arquivo-base", criarAba(conteudoArquivoBase()));
        abas.addTab("Comparação", criarAba(conteudoComparacao()));
        abas.addTab("Resultados", criarAba(conteudoResultados()));
        abas.addTab("Abas do resultado", criarAba(conteudoAbas()));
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

    private static String conteudoArquivoBase() {
        return html("""
                <h2>Arquivo-base e dois comparadores</h2>
                <p>O programa trabalha com um <b>arquivo-base</b> e mais dois arquivos
                comparados individualmente com ele.</p>

                <h3>1. Escolha o arquivo-base</h3>
                <p>Na tela inicial, clique em <b>Escolher arquivo-base...</b>. Ele será a
                referência das duas comparações.</p>

                <h3>2. Adicione os dois arquivos</h3>
                <p>Use <b>Escolher e comparar...</b> nos campos <b>Arquivo 1</b> e
                <b>Arquivo 2</b>. Cada arquivo abre em uma <b>janela de comparação
                separada</b>, já com o arquivo-base como referência. As duas janelas são
                independentes: em cada uma você pode escolher a aba da planilha, ajustar
                colunas e conferir os resultados.</p>

                <h3>3. Gere o consolidado</h3>
                <p>Quando as duas comparações terminarem, o botão
                <b>Abrir consolidado dos três arquivos</b> fica disponível. Ele reúne o
                arquivo-base e os dois arquivos comparados em uma única visão, com os
                exames, convênios e datas de cada origem.</p>
                <p>No consolidado, use <b>Exportar consolidado...</b> para salvar a visão
                em XLSX, HTML, CSV ou TXT.</p>

                <h3>Observações</h3>
                <ul>
                <li>O arquivo-base precisa ser o mesmo nas duas comparações (mesma aba e
                mesma coluna) para liberar o consolidado.</li>
                <li>Para trocar o arquivo-base, escolha outro; as duas comparações são
                reiniciadas.</li>
                <li>Use <b>Recomeçar</b> no menu <b>Arquivo</b> para limpar tudo e começar
                de novo.</li>
                </ul>
                """);
    }

    private static String conteudoComparacao() {
        return html("""
                <h2>Comparar arquivos</h2>
                <p>O programa compara nomes de pacientes ou registros entre arquivos CSV e XLSX.</p>

                <h3>1. Confira os arquivos</h3>
                <p>Na janela de comparação, o <b>arquivo-base</b> já vem preenchido no
                <b>Arquivo 1</b>. O <b>Arquivo 2</b> é o arquivo escolhido na tela inicial.
                Você pode trocar os arquivos e arrastar outros para os campos.</p>

                <h3>2. Confira o tipo, a aba e a coluna de nomes</h3>
                <p>O tipo é identificado pela extensão, mas pode ser escolhido manualmente.
                Em planilhas, escolha uma aba ou marque <b>Comparar todas as abas</b>.
                O programa tenta encontrar a coluna de nomes automaticamente; se necessário,
                informe o nome ou o número da coluna, começando em 1.</p>

                <h3>3. Clique em Comparar</h3>
                <p>A comparação começa automaticamente ao abrir a janela, mas você pode
                ajustar as opções e clicar em <b>Comparar</b> novamente. Os nomes são
                comparados sem acentos, sem diferença de maiúsculas/minúsculas e sem espaços
                extras. Nomes parecidos, como erros de digitação ou sobrenomes adicionais,
                aparecem na aba <b>Nomes semelhantes</b>.</p>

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
                <p>As contagens aparecem nos títulos das abas. A aba <b>Abas do resultado</b>
                deste guia explica o que cada uma mostra.</p>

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

    private static String conteudoAbas() {
        return html("""
                <h2>O que cada aba faz</h2>
                <p>As abas aparecem depois da comparação. Algumas só existem no modo normal, no
                modo congelado ou quando os arquivos têm a coluna correspondente.</p>

                <h3>1. Consolidado</h3>
                <p>Reúne os pacientes dos arquivos comparados em uma linha por paciente. Mostra o
                <b>Nome</b>, os <b>Exames</b> (cada um em uma etiqueta colorida conforme o arquivo
                de origem), os <b>Convênios</b> e as <b>Datas</b> de cada arquivo. Está disponível
                na comparação normal e no modo congelado.</p>

                <h3>2. Nomes iguais</h3>
                <p>Lista os nomes encontrados nos dois arquivos, com os exames e convênios de cada
                lado, a linha de origem e a coluna <b>Situação</b>: idêntico, grafia diferente,
                exames e/ou convênios diferentes.</p>

                <h3>3. Conferência de exames</h3>
                <p>Confere, exame por exame, se o procedimento consta nos dois arquivos. Mostra
                <b>Feito</b> (Sim/Não), o <b>Motivo</b> e a <b>Data</b>. Quando um dos arquivos
                não tem coluna de exame, a aba aparece como indisponível.</p>

                <h3>4. Convênios</h3>
                <p>Mostra o nome do paciente uma única vez e, lado a lado, os exames e os convênios
                de cada arquivo. Inclui pacientes exclusivos de um dos lados e pacientes sem
                convênio. Só aparece quando os dois arquivos têm coluna de convênio.</p>

                <h3>5. Só no Resultado anterior / Só no &lt;arquivo&gt;</h3>
                <p>No modo congelado, mostram os registros que existem apenas no resultado anterior
                ou apenas no novo arquivo, com linha, nome, exame, convênio e data. No modo normal,
                as abas <b>Só em &lt;arquivo 1&gt;</b> e <b>Só em &lt;arquivo 2&gt;</b> fazem o
                mesmo para os registros exclusivos de cada arquivo.</p>

                <h3>6. Nomes semelhantes</h3>
                <p>Mostra pares de nomes parecidos que podem ser a mesma pessoa, com o percentual
                de similaridade, exames, convênios e datas dos dois lados.</p>

                <h3>7. Nomes duplicados</h3>
                <p>Mostra registros repetidos dentro do mesmo arquivo (mesmo nome, exame e
                convênio), com as linhas em que aparecem e a data.</p>

                <h3>8. Resultado final</h3>
                <p>Disponível no modo congelado. Reúne em uma lista tudo que precisa de conferência:
                exames diferentes, convênios diferentes, registros só no anterior, só no novo,
                semelhantes e duplicados. Nessa aba, <b>SUS CONTRATO</b> é equivalente a
                <b>SUS</b>.</p>

                <h3>Observações</h3>
                <ul>
                <li>O número entre parênteses no título da aba mostra quantos registros ela contém.</li>
                <li>Use a barra <b>Filtrar</b> ou <b>Ctrl+F</b> para pesquisar dentro da aba.</li>
                <li>No modo normal não existe a aba <b>Resultado final</b>; no modo congelado os
                títulos usam <b>anterior</b> e <b>novo</b>.</li>
                <li>Se um dos arquivos não tiver exame ou convênio, as abas dessa comparação ficam
                indisponíveis e o rodapé informa o motivo.</li>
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
                <li>Clique em <b>Escolher novo arquivo...</b>.</li>
                <li>Escolha o terceiro arquivo (CSV ou XLSX).</li>
                <li>Se for uma planilha, escolha a aba na caixa <b>Aba</b>.</li>
                <li>Clique em <b>Comparar</b>.</li>
                </ol>
                <p>O resultado mostra o <b>Resultado anterior</b> de um lado e o novo arquivo do
                outro. A aba escolhida fica na caixa <b>Aba</b> e é reutilizada quando o mesmo
                arquivo já está em uso. Para trocar, altere a caixa e clique em <b>Comparar</b>
                novamente.</p>

                <h3>Abas do modo congelado</h3>
                <p>Além das abas da comparação normal, aparecem <b>Resultado final</b> e
                <b>Consolidado</b>. A aba <b>Abas do resultado</b> deste guia descreve todas as
                abas.</p>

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
                </ul>
                """);
    }
}
