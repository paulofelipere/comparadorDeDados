package org.example.cli;

/**
 * Texto de ajuda exibido com {@code --ajuda} ou em caso de erro de uso.
 */
public final class Ajuda {

    private Ajuda() {
    }

    public static String texto() {
        return """
                ============================================================
                 COMPARADOR DE NOMES - CSV / XLSX
                ============================================================

                Uso:
                  java -jar leituracsv.jar
                  java -jar leituracsv.jar --gui [arquivo1 arquivo2]
                  java -jar leituracsv.jar <arquivo1> <arquivo2> [opções]
                  java -jar leituracsv.jar --converter-pdf <entrada.pdf> [saida.xlsx]
                  java -jar leituracsv.jar --gerar-exemplos [--dir-exemplos <pasta>]

                Sem argumentos, abre a interface gráfica. Os dois arquivos podem ser
                CSV, XLSX (ou XLS) ou um de cada tipo. O tipo é identificado pela
                extensão; use --tipo1/--tipo2 para forçar. Com --todas-abas, cada aba
                dos arquivos XLSX é comparada separadamente; as abas são pareadas pelo
                nome e, quando necessário, pela ordem.

                Se os arquivos tiverem colunas de Exame e Convênio/Plano (ou Categoria),
                esses dados também são comparados e exibidos automaticamente.

                Na janela, as abas de cada XLSX são listadas nos campos Aba 1/Aba 2 e
                podem ser navegadas com os botões < e >. O botão Adicionar arquivo...
                inclui mais arquivos, que são comparados com o Arquivo 1 (referência).
                O menu Ferramentas → Converter PDF em XLSX... abre o conversor de PDF.
                No modo console, a comparação é entre dois arquivos por execução.

                Opções:
                  --gui                        Abre a interface gráfica (padrão sem argumentos)
                  --tipo1 <csv|xlsx>           Tipo do arquivo 1 (padrão: pela extensão)
                  --tipo2 <csv|xlsx>           Tipo do arquivo 2 (padrão: pela extensão)
                  --coluna1 <nome|número>      Coluna dos nomes no arquivo 1 (padrão: detecta)
                  --coluna2 <nome|número>      Coluna dos nomes no arquivo 2 (padrão: detecta)
                  --aba1 <nome|número>         Aba do arquivo 1, se for XLSX (padrão: primeira)
                  --aba2 <nome|número>         Aba do arquivo 2, se for XLSX (padrão: primeira)
                  --todas-abas                 Compara todas as abas dos arquivos XLSX
                  --delimitador <caractere>    Delimitador dos arquivos CSV (padrão: detecta)
                  --encoding <charset>         Codificação dos arquivos CSV (padrão: detecta)
                  --limiar <0-1>               Similaridade mínima para "semelhante" (padrão: 0.88)
                  --sem-similaridade           Não procura nomes parecidos
                  --mostrar-iguais             Lista também os nomes idênticos (com exames/convênios)
                  --sem-cabecalho1             Primeira linha do arquivo 1 é dado, não cabeçalho
                  --sem-cabecalho2             Primeira linha do arquivo 2 é dado, não cabeçalho
                  --relatorio <arquivo>        Salva relatório em .csv, .html ou .txt
                  --gerar-exemplos             Cria arquivos de exemplo na pasta ./dados
                  --dir-exemplos <pasta>       Pasta dos exemplos (padrão: dados)
                  -h, --ajuda                  Exibe esta ajuda

                Exemplos:
                  java -jar leituracsv.jar
                  java -jar leituracsv.jar pessoas1.csv pessoas2.csv
                  java -jar leituracsv.jar planilha1.xlsx planilha2.xlsx
                  java -jar leituracsv.jar planilha1.xlsx planilha2.xlsx --todas-abas
                  java -jar leituracsv.jar a.csv b.xlsx --coluna1 "Nome" --coluna2 "Nome Completo"
                  java -jar leituracsv.jar a.csv b.csv --tipo1 csv --tipo2 csv --relatorio saida.html
                  java -jar leituracsv.jar --converter-pdf relatorio.pdf relatorio.xlsx

                Conversão de PDF:
                  --converter-pdf <pdf> [xlsx]  Converte o PDF em XLSX
                                                (planilha contínua; SUS/Rx em colunas; OCR em
                                                PDFs escaneados)

                Códigos de saída:
                  0 = nenhuma diferença encontrada
                  1 = diferenças encontradas
                  2 = erro de uso, de leitura ou de gravação
                """;
    }
}
