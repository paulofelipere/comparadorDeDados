# Comparador de Dados — CSV / XLSX

Programa Java que lê **dois arquivos** e compara os nomes de pessoas encontrados neles.
Os arquivos podem ser **dois CSVs**, **duas planilhas XLSX** ou **um de cada tipo**.
Pode ser usado em uma **janela** (interface gráfica) ou pela **linha de comando**.
Também inclui um módulo de **conversão de PDF para XLSX**.

O programa foi feito para responder perguntas como:

- Os nomes das duas bases são exatamente os mesmos?
- Quem está no arquivo 1 e não está no arquivo 2 (e vice-versa)?
- Algum nome foi digitado de forma diferente (acento, maiúscula, espaço a mais)?
- Algum nome parece ser a mesma pessoa, mas com erro de digitação ou sobrenome a mais?
- Existem nomes repetidos dentro do mesmo arquivo?

## Funcionalidades

- **Escolha do tipo de cada arquivo**: CSV, XLSX ou **Automático** (pela extensão).
- **Qualquer combinação**: CSV+CSV, XLSX+XLSX ou CSV+XLSX.
- **Comparação aba por aba**: opção para comparar **todas as abas** de cada planilha, com
  resultado separado por aba e um resumo geral.
- **Navegação pelas abas**: as abas de cada XLSX são listadas na janela e podem ser percorridas
  com botões de anterior/próximo.
- **Vários arquivos**: botão **Adicionar arquivo...** para incluir mais arquivos; cada arquivo
  adicional é comparado com o **Arquivo 1 (referência)**.
- **Arquivo-base com duas comparações independentes**: a tela inicial recebe o arquivo-base e
  abre cada um dos dois arquivos em uma janela própria, comparada individualmente com a base.
- **Conversão de PDF para XLSX**: extrai tabelas de PDFs e gera uma planilha contínua, pelo menu
  da janela ou pela linha de comando.
- **OCR embutido**: PDFs escaneados (somente imagem) também são processados com Tesseract.
- **Extração de atendimentos**: reconhece relatórios SUS e Rx e separa automaticamente
  **Paciente**, **Exame** e **Convênio** em colunas.
- **Leitura automática de CSV**: detecta codificação (UTF-8, BOM, Windows-1252) e delimitador
  (`,` `;` tabulação `|`), com suporte a campos entre aspas.
- **Leitura de XLSX** (e também XLS) com Apache POI: escolhe a primeira aba ou a aba indicada
  para cada arquivo. Se a planilha estiver aberta no Excel/LibreOffice e a leitura direta for
  bloqueada, o programa lê automaticamente uma cópia temporária.
- **Detecção automática da coluna de nomes** pelo cabeçalho (`Nome`, `Nome Completo`, `Name`,
  `Cliente`, `Colaborador` etc.) ou pelo conteúdo das colunas.
- **Comparação normalizada**: ignora acentos, maiúsculas/minúsculas e espaços repetidos.
- **Exames e convênios**: quando os arquivos têm colunas de exame e convênio/plano (ou
  categoria), esses dados são agrupados por paciente, comparados e exibidos em colunas.
- **Conferência de exames**: aba que junta os dois arquivos e informa, por paciente e exame,
  se o procedimento foi confirmado (**Sim/Não**) e o motivo, tolerando nomes de exames semelhantes.
  A coluna de exame é reconhecida pelos cabeçalhos **Exame**, **Procedimento** ou **Atividade**.
- **Aba Consolidado**: reúne uma linha por paciente, com os exames coloridos pela origem e os
  convênios/datas de cada arquivo.
- **Resultado final**: no modo congelado, lista tudo que ainda precisa de conferência em uma
  única aba.
- **Detecção de nomes parecidos** usando Jaro-Winkler, Levenshtein e similaridade por palavras
  (percentual configurável).
- **Interface gráfica em janela (Swing)** com seleção/arraste de arquivos, escolha do tipo,
  abas por categoria e exportação do relatório.
- **Relatório no terminal** e exportação para **XLSX** (uma planilha por aba), **CSV**, **HTML** ou **TXT**.
- **Códigos de saída** para uso em scripts/CI.

