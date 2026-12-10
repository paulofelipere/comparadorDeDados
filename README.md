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

## Requisitos

- Java 21 ou superior
- O Maven Wrapper já está incluído no projeto; não é necessário ter o Maven instalado
  (também funciona com um Maven 3.9+ instalado ou com o Maven embutido do IntelliJ IDEA)

## Como compilar

Na pasta do projeto, use o Maven Wrapper:

```powershell
.\mvnw.cmd clean package
```

No Linux/macOS:

```bash
./mvnw clean package
```

O Maven gera o jar executável `target/leituracsv.jar` com todas as dependências.

> Também é possível usar um Maven já instalado (`mvn clean package`) ou o Maven embutido do
> IntelliJ IDEA: abra `pom.xml`, aguarde o download das dependências e execute
> **Maven → Lifecycle → package**. Para executar a classe `org.example.Main` diretamente no IDE,
> há configurações prontas em *.idea/runConfigurations*.

## Interface gráfica

![Tela inicial com o arquivo-base e os dois arquivos](docs/interface-base.png)

Abra a janela executando o jar **sem argumentos**:

```powershell
java -jar target\leituracsv.jar
```

Ou, no IntelliJ IDEA, execute a configuração **Interface gráfica** (ou a classe `Main` sem
argumentos).

A tela inicial permite:

- escolher o **arquivo-base** pelo botão **Escolher arquivo-base...**;
- escolher dois arquivos com **Escolher e comparar...**; cada um abre em uma
  **janela de comparação separada**, já com o arquivo-base como referência;
- acompanhar, na tela inicial, quantos registros foram comparados em cada janela;
- abrir o **consolidado dos três arquivos** quando as duas comparações terminarem.

### Janela de comparação

Cada arquivo escolhido abre uma janela própria, com o arquivo-base já preenchido no
**Arquivo 1** e o arquivo escolhido no **Arquivo 2**. A comparação começa automaticamente,
mas pode ser refeita após ajustar as opções. A janela permite:

- escolher o **tipo de cada arquivo** na lista ao lado do campo: **Automático**, **CSV** ou
  **XLSX** — assim é possível comparar CSV com CSV, XLSX com XLSX ou um de cada;
- navegar pelas abas de cada planilha nas listas **Aba 1** e **Aba 2**, usando os botões
  **&lt;** e **&gt;**;
- adicionar mais arquivos com **Adicionar arquivo...**; eles aparecem na lista de
  **Arquivos adicionais** e podem ser removidos;
- marcar **Comparar todas as abas (XLSX)** para verificar cada aba das planilhas e navegar
  pelos resultados no seletor **Comparação** (que também tem botões de anterior/próximo);
- detectar as colunas de nomes automaticamente ou informar a coluna por nome/número;
- escolher o delimitador/codificação dos CSVs;
- ligar/desligar a busca por nomes parecidos e ajustar o limiar de similaridade;
- ver as contagens nas abas de resultado;
- revisar os detalhes nas abas **Consolidado**, **Nomes iguais**, **Conferência de exames**,
  **Convênios**, **Só em <arquivo>**, **Nomes semelhantes**, **Nomes duplicados** e, no modo
  congelado, **Resultado final**, com ordenação pelas colunas. Os títulos das colunas usam o
  nome do arquivo no lugar de **Arquivo 1/2** e **Exames 1/2**;
- visualizar os **exames** e **convênios** de cada lado nas tabelas e nas diferenças;
- exportar o relatório em **XLSX**, **HTML**, **CSV** ou **TXT**;
- converter PDF em XLSX pelo menu **Ferramentas → Converter PDF em XLSX...**;
- fechar a janela sem encerrar o programa.

Atalhos: `Ctrl+O` escolhe o arquivo 1, `Ctrl+Shift+O` escolhe o arquivo 2, `Ctrl+E` exporta o
relatório e `Enter` dispara a comparação.

### Consolidado dos três arquivos

Quando as duas comparações terminam, a tela inicial libera o botão
**Abrir consolidado dos três arquivos**. Ele reúne, em uma janela própria:

- uma linha por paciente;
- os **exames** de cada origem, com etiquetas coloridas;
- os **convênios** e as **datas** em colunas separadas por arquivo;
- uma legenda com a cor de cada arquivo.

O botão **Exportar consolidado...** grava apenas essa visão em **XLSX**, **HTML**, **CSV**
ou **TXT**. Para liberar o consolidado, as duas comparações precisam usar o mesmo
arquivo-base (mesma aba e mesma coluna).

![Janela do consolidado dos três arquivos](docs/interface-consolidado-3.png)

### Opções avançadas

![Opções avançadas](docs/interface-opcoes.png)

As opções avançadas ficam **recolhidas por padrão** para deixar a tela mais limpa. Clique em
**Opções avançadas** para mostrá-las ou em **Ocultar opções** para fechá-las novamente.

- **Coluna 1 / Coluna 2** — coluna dos nomes em cada arquivo; deixe vazio para detecção automática.
- **Limiar** — sensibilidade da busca por nomes parecidos (padrão `0,88`).
- **Semelhança de exames (%)** — quanto os nomes dos exames podem diferir para serem considerados
  o mesmo procedimento na aba *Conferência de exames* (padrão `80%`).
- **Delimitador (CSV)** e **Codificação (CSV)** — use somente se a detecção automática do CSV falhar.
- **Procurar nomes parecidos** — compara variações como `Lucas Pereira` × `Lucas Pereia`.
- **Arquivo 1/2 sem cabeçalho** — marque se a primeira linha já for dado.
- **Restaurar padrões** — volta colunas, limiares, formato e cabeçalho aos valores iniciais.

As abas de cada planilha e a opção **Comparar todas as abas (XLSX)** permanecem sempre visíveis na
parte principal da janela.

### Adicionar mais arquivos

![Vários arquivos na janela](docs/interface-multiplos.png)

Dentro de uma janela de comparação, use o botão **Adicionar arquivo...** para incluir um ou
vários arquivos de uma vez. Eles aparecem na lista **Arquivos adicionais** e podem ser removidos
pelo botão **Remover**.

- O **Arquivo 1** é a referência (o arquivo-base da tela inicial).
- O **Arquivo 2** e todos os arquivos adicionais são comparados com o Arquivo 1.
- O seletor **Comparação** mostra cada par verificado (`1 x 2`, `1 x 3`, ...), permitindo navegar
  pelos resultados.
- A exportação do relatório usa a **comparação selecionada** no seletor. Para exportar outro
  par, selecione-o antes de exportar.

Os arquivos adicionais usam o tipo identificado pela extensão (`.csv`, `.xlsx` ou `.xls`), a
primeira aba de cada planilha, detecção automática da coluna de nomes e as opções globais de
delimitador, codificação, limiar e similaridade. Se **Comparar todas as abas (XLSX)** estiver
marcado, todas as abas dos arquivos adicionais também são comparadas. Para escolher uma aba ou
coluna específica de um arquivo adicional, compare-o como **Arquivo 2** em uma execução separada.

> A comparação com mais de dois arquivos está disponível na janela. No modo console, a comparação
> continua sendo entre dois arquivos por execução.

### Congelar resultado e comparar novo arquivo

![Resultado congelado](docs/interface-congelado.png)

Depois de comparar dois arquivos, clique em **Congelar resultado**. O programa cria uma base
consolidada com a **união** dos registros comparados (paciente/exame/convênio/data, sem duplicar
o mesmo registro) e mostra o painel **Resultado anterior (congelado): N registro(s)**.

- **Escolher novo arquivo...** abre o seletor de arquivo. Depois, o painel exibe o **Novo
  arquivo** e a caixa **Aba**; escolha a aba e clique em **Comparar**. Para CSV, não há aba.
- Depois que um arquivo já está em uso, a aba escolhida fica **fixa** na caixa e é reutilizada
  nas próximas comparações. Para trocar, altere a caixa e clique em **Comparar** novamente.
- O resultado anterior continua no seletor **Comparação**; a nova comparação aparece como
  **Resultado anterior x nome-do-arquivo**.
- A aba **Resultado final** reúne, em uma única lista, tudo que precisa de conferência:
  **Exames diferentes**, **Convênios diferentes**, **Só no resultado anterior**,
  **Só no novo arquivo**, **Semelhantes** e **Duplicados**. O tooltip da aba informa que
  **SUS CONTRATO** foi considerado equivalente a **SUS**.
- A aba **Consolidado** junta os dados dos arquivos comparados em uma linha por paciente
  (dois arquivos no modo normal ou três no modo congelado): **Nome**, **Exames**,
  **Convênio 1..N** e **Data 1..N**. Cada arquivo tem sua própria coluna de convênio e de
  data, na ordem dos arquivos (primeiro, segundo e, no modo congelado, novo); se um
  arquivo tiver mais de um convênio/data para o paciente, os valores são separados por `;`.
  Datas equivalentes em formatos diferentes (`19/10/2026` e `10/19/26`) são normalizadas
  para `dd/MM/yyyy`, mas continuam aparecendo na coluna de cada arquivo. A coluna **Data**
  de um arquivo só é exibida quando ele possui pelo menos uma data preenchida; as colunas
  visíveis são numeradas em sequência (**Data 1**, **Data 2**...). Na coluna **Exames**,
  cada exame aparece em uma linha como uma etiqueta com o **fundo na cor do arquivo de
  origem**, acompanhada de uma legenda acima da tabela; exames presentes em mais de um
  arquivo usam o fundo cinza-escuro, e o tooltip da célula mostra de quais arquivos cada
  exame veio. Nomes com pequenos erros de grafia (uma letra trocada, faltando ou sobrando,
  ou partículas repetidas) são agrupados como o mesmo paciente. Na **exportação XLSX**, cada
  exame ocupa uma linha com o fundo na cor do arquivo e o nome/convênios/datas do paciente
  mesclados verticalmente; o HTML mantém as mesmas etiquetas coloridas. A planilha inclui uma
  legenda com o nome de cada arquivo e sua cor.
- A aba **Resultado final** mostra o fechamento: **Conciliados**, **Divergentes**,
  **Só no anterior**, **Só no novo**, **Semelhantes** e **Duplicados**, além da lista de
  pendências. Nela, **SUS CONTRATO** é tratado como equivalente a **SUS**.
- As abas de resultado mostram a quantidade de registros de cada categoria no próprio título,
  deixando claro o que pertence ao resultado congelado e o que veio do novo arquivo.
- As abas usam **Só no Resultado anterior** e **Só no <nome do arquivo>**. O nome do
  arquivo é abreviado com `…` quando necessário, e o nome completo aparece no tooltip.
- É possível adicionar outros arquivos; cada um é comparado com a mesma base e as comparações
  anteriores são preservadas no seletor.
- **Congelar resultado** novamente atualiza a base, incluindo todos os arquivos já comparados.
- **Remover comparação** remove da lista a comparação selecionada. A base congelada não é
  alterada; se for a última comparação, o congelamento também é descartado.
- **Descongelar** descarta a base congelada.
- O relatório exportado corresponde à **comparação selecionada** no seletor — por exemplo, a
  comparação do novo arquivo com o resultado anterior.
- Se um dos arquivos não tiver coluna de exame ou de convênio, esse campo **não é comparado** e
  não gera falsas diferenças em todos os registros. O rodapé avisa quais campos ficaram fora da
  comparação e a aba de conferência aparece como **indisponível** quando não há exames.

![Novo arquivo e aba no resultado congelado](docs/interface-congelado-box.png)

![Dados consolidados dos arquivos comparados](docs/interface-consolidado.png)

### Conferência de exames

A aba **Conferência de exames** junta os registros dos dois arquivos e responde, para cada
paciente e exame, se o procedimento foi realizado:

| Nome | Exame | Feito | Motivo | Data |
|---|---|---|---|---|
| Ana Paula | HEMOGRAMA COMPLETO | Sim | Confirmado nos dois arquivos | 25/08/2026 |
| Bruno Carvalho | RADIOGRAFIA DE TORAX | Não | Não consta no arquivo pacientes2.xlsx | 25/08/2026 / 03/09/2026 |
| Carlos Pereira | HEMOGRAMA COMPLETO | Não | Não consta no arquivo pacientes1.csv | 03/09/2026 |

- **Feito** é `Sim` somente quando o exame é localizado nos **dois** arquivos; caso contrário é
  `Não`.
- **Motivo** explica o resultado. Quando os nomes são diferentes, a linha mostra qual foi o exame
  encontrado no outro arquivo e o percentual de semelhança — por exemplo:
  `Confirmado nos dois arquivos — em pacientes2.xlsx: "ToraxPerfil" (100% de semelhança)`.
  Quando a grafia é apenas uma variação da mesma forma canônica, o motivo diz
  `equivalente em pacientes2.xlsx`.
- Nas mensagens, **arquivo 1** e **arquivo 2** são substituídos pelo nome real de cada
  arquivo. No modo congelado, a base aparece como **Resultado anterior**.
- A conferência também aparece nas exportações **HTML** e **XLSX**.
- Pacientes que só existem em um arquivo têm os seus exames listados com `Não` e o motivo
  `Não consta no arquivo <nome do arquivo>`.
- A coluna **Data** (última da tabela) mostra a data do exame em cada arquivo; quando as datas
  são diferentes, aparecem separadas por ` / `.

#### Como os exames são comparados

A comparação de exames usa um algoritmo próprio (limiar padrão de **80%**, ajustável em
*Opções avançadas*), pensado para as variações comuns entre sistemas:

- **Palavras coladas**: `ToraxPA`, `ColLombosacraAP`, `Mao EAP` e `Ombro DScapula Y` são
  segmentados em parte do corpo + lado + incidência.
- **Abreviações e sinônimos**: `RX` = `RADIOGRAFIA`, `US`/`USG`/`ECOGRAFIA` =
  `ULTRASSONOGRAFIA`, `TC`/`TAC`/`CT` = `TOMOGRAFIA`, `RM`/`RNM` = `RESSONANCIA`,
  `ECG`/`EKG` = `ELETROCARDIOGRAMA`, `COL` = `COLUNA`, `TOR` = `TORAX`, `TIBIO-TARSICA` =
  `TORNOZELO`, `COXO-FEMORAL` = `QUADRIL`, `PELVE` = `BACIA`, `FEMUR`/`FEMORAL`/`FEMURAL` =
  `COXA`, `UMERO` = `BRACO`, `SELA TURSICA` = `SELA TURCA`, `PAPANICOLAU` = `CITOLOGIA ONCOTICA`,
  entre outros.
- **Ordem das palavras e palavras de ligação** (`de`, `da`, `do`, `em`, `ou`) não influenciam:
  `TORAX RADIOGRAFIA` equivale a `RADIOGRAFIA DE TORAX`.
- **Incidências** (`AP`, `PA`, `perfil`, `lateral`, `oblíqua`, `axial`, `Hirtz`, `Caldwell`,
  `Waters`, `2 posições`…) não mudam o procedimento: `RADIOGRAFIA DE TORAX (PA E PERFIL)` ×
  `ToraxPerfil`.
- **Lado (direito/esquerdo/bilateral)**: quando um dos arquivos não informa o lado, ele não
  impede o pareamento; quando os dois informam, precisam coincidir.
- **`COLUNA CERVICAL` × `Cervical`** e **`COLUNA LOMBAR` × `Lombar`** são tratados como o mesmo
  exame.
- **Modalidade**: `RADIOGRAFIA`, `TOMOGRAFIA`, `RESSONANCIA`, `ULTRASSONOGRAFIA` etc. precisam ser
  compatíveis; quando só um lado informa, a modalidade é considerada implícita.
- **Vocabulário de exames e procedimentos**: os nomes extraídos do arquivo `INFORMAÇÕES GERAIS`
  (RX geral, cardiologia, oftalmologia, ginecologia, ultrassom/ecocardiograma, nutrição,
  psicologia, odontologia e fisioterapia) ficam em
  `src/main/resources/exames/exames-conhecidos.txt` e alimentam o dicionário de termos. Dessa lista
  vêm equivalências como `quirodáctilo` = mão, `pododáctilo` = pé, `omoplata` = escápula,
  `adenoides` = cavum, `cóccix` = coccígea, `tibiotársica` = tornozelo, `sacroilíacas` =
  sacro-ilíaca, `ultrassom` = ultrassonografia e `canal` = endodontia.
- **Erros de digitação simples, singular/plural e gênero** são tolerados:
  `HEMOGRAMA COMPLTO`, `RADIOGRAFIAS DE TORAX` e `HEMOGRAMA COMPLETA`.
- **Qualificador extra** é aceito quando o restante coincide: `HEMOGRAMA COMPLETO 8H` ×
  `HEMOGRAMA COMPLETO`.
- **Exames realmente diferentes continuam separados**: `TORAX` × `COLUNA TORACICA`, `TC` × `RM`,
  `COM CONTRASTE` × sem contraste, `8H` × `12H`, `HEPATITE A` × `HEPATITE B`,
  `OSSOS DA FACE` × `SEIOS DA FACE` e `JOELHO DIREITO` × `JOELHO ESQUERDO`.
- Se achar que o critério está rígido ou frouxo demais, ajuste **Semelhança de exames (%)** e
  compare novamente.

### Convênios dos pacientes

A aba **Convênios** mostra o nome do paciente uma única vez e, lado a lado, os exames e os
convênios de cada arquivo. Também entram na lista os pacientes que existem em apenas um dos
arquivos e os que não têm convênio.

| Nome | Exames — arquivo 1 | Convênio — arquivo 1 | Exames — arquivo 2 | Convênio — arquivo 2 |
|---|---|---|---|---|
| Ana Paula | HEMOGRAMA COMPLETO | SUS | HEMOGRAMA COMPLETO | SUS CONTRATO |
| Bruno Lima | RX TORAX | DX | RX TORAX | SUS |
| Renata Cardoso | — | — | TOMOGRAFIA | UNIMED |
| Carla Souza | MAMOGRAFIA; USG | — | — | — |

![Aba Convênios com exames e convênios de cada arquivo](docs/interface-convenios.png)

- A comparação dos convênios ignora a ordem e usa a mesma normalização do restante do programa:
  **SUS CONTRATO** é equivalente a **SUS**.
- Os exames também aparecem dos dois lados; vários exames do mesmo paciente são separados por
  `;` na mesma célula.
- Pacientes que só existem em um arquivo aparecem com `—` no lado em que não estão.
  Pacientes sem convênio também aparecem, com `—` nas colunas de convênio.
- A aba só é exibida quando os dois arquivos possuem coluna de convênio.
- A contagem da aba mostra quantos pacientes foram listados; o tooltip informa quantos têm
  convênios diferentes ou não têm correspondência no outro arquivo.

### Abas do resultado

Depois de comparar, a janela mostra o resultado em abas. A quantidade de registros aparece no
título de cada uma, e as abas com registros têm a barra **Filtrar** e ordenação pelas colunas.

| Aba | Disponibilidade | O que mostra |
|---|---|---|
| **Consolidado** | Comparação normal e modo congelado | Uma linha por paciente com **Nome**, **Exames**, **Convênio 1..N** e **Data 1..N**. Cada exame é uma etiqueta com a cor do arquivo de origem; convênios e datas ficam em colunas separadas por arquivo. |
| **Nomes iguais** | Sempre | Nomes dos dois lados, exames, convênios, linha de origem, **Situação** e **Data**. |
| **Conferência de exames** | Quando os dois arquivos têm coluna de exame | Exame por exame, **Feito** (Sim/Não), **Motivo** e **Data**. |
| **Convênios** | Quando os dois arquivos têm coluna de convênio | Nome uma vez, exames e convênios de cada arquivo, incluindo exclusivos e sem convênio. |
| **Só no Resultado anterior / Só no <arquivo>** | Sempre | Registros exclusivos de cada lado. |
| **Nomes semelhantes** | Sempre | Pares parecidos, similaridade, exames, convênios e datas. |
| **Nomes duplicados** | Sempre | Registros repetidos no mesmo arquivo. |
| **Resultado final** | Somente no modo congelado | Lista de pendências: exames diferentes, convênios diferentes, exclusivos, semelhantes e duplicados. |

- No **Consolidado**, nomes com pequenos erros de grafia são agrupados como o mesmo paciente.
  Exames presentes em mais de um arquivo usam uma cor compartilhada; a legenda acima da tabela
  identifica a cor de cada arquivo.
- Na **exportação XLSX**, o Consolidado mantém um exame por linha, com o nome, os convênios e as
  datas do paciente mesclados verticalmente; o HTML usa as mesmas etiquetas coloridas.
- A aba **Resultado final** só aparece no modo congelado e considera **SUS CONTRATO** equivalente
  a **SUS**. O tooltip da aba informa essa equivalência.

### Converter PDF em XLSX

![Conversão de PDF para XLSX](docs/dialogo-pdf.png)

Use o menu **Ferramentas → Converter PDF em XLSX...**. Na janela:

1. escolha o arquivo **PDF**;
2. confira o nome do arquivo **XLSX** de saída (ele é sugerido automaticamente);
3. clique em **Converter**.

A mesma explicação está disponível em **Ajuda → Como funciona**, na aba **PDF → XLSX**:

![Como funciona — PDF para XLSX](docs/interface-como-funciona-pdf.png)

Para PDFs em geral, todas as páginas com conteúdo são reunidas em uma **única aba contínua**,
chamada `Dados`. Cabeçalhos idênticos repetidos no início das páginas seguintes são removidos.
A primeira linha da aba é destacada e a linha de cabeçalho fica congelada. A conversão tenta
reconhecer tabelas com linhas/colunas; se não encontrar, usa o texto da página separado por
tabulação, ponto e vírgula, barra vertical ou espaços repetidos.

#### Relatórios de atendimentos (SUS/Rx)

Alguns relatórios são reconhecidos automaticamente e geram a aba **`Atendimentos`** com os dados
separados em colunas:

`Paciente` | `Exame` | `Convenio` | `Data` | `CodigoPaciente` | `CodigoExame` | `Quantidade` | `Pagina`

- **SUS** — relatórios do tipo “Recepção de Exames”: o convênio é preenchido como `SUS`; os
  códigos e as quantidades vêm do relatório. A data não existe nesse formato e fica em branco.
- **SUS agrupado** — “Recepção de Exames” com **Agrupamento = Exame e Usuário e Data**:
  paciente, exame, data, código do paciente, código do exame e quantidade são extraídos mesmo
  quando as colunas aparecem em linhas separadas no PDF.
- **Rx** — relatórios do tipo “Controle de exames”: paciente, exame, data e convênio são lidos
  das colunas do PDF.

A detecção é feita pelo cabeçalho do relatório; não é necessário escolher o formato. Se um PDF não
for reconhecido como um desses relatórios, a conversão genérica para a aba `Dados` é usada.

Para **comparar** os atendimentos, converta cada PDF em XLSX e use os dois XLSX no comparador.
As colunas `Paciente`, `Exame` e `Convenio` são reconhecidas automaticamente e aparecem no
resultado, incluindo as diferenças de exames e convênios.

PDFs **escaneados** (somente imagem) são processados com OCR embutido (Tesseract, português e
inglês). Nesses casos, o processamento pode demorar mais e pequenas diferenças de reconhecimento
são possíveis. Se o OCR identificar uma tabela com colunas de paciente, exame, data e
categoria/convênio, os dados também são separados em colunas; caso contrário, o texto é gravado na
aba `Dados`.

## Modo console (linha de comando)

### 1. Comparar dois arquivos

```bash
# dois CSVs
java -jar target/leituracsv.jar lista1.csv lista2.csv

# duas planilhas
java -jar target/leituracsv.jar planilha1.xlsx planilha2.xlsx

# duas planilhas, comparando todas as abas
java -jar target/leituracsv.jar planilha1.xlsx planilha2.xlsx --todas-abas

# um CSV e uma planilha
java -jar target/leituracsv.jar pessoas.csv pessoas.xlsx
```

O tipo é identificado automaticamente pela extensão. Se os arquivos não tiverem extensão
reconhecível, informe-o com `--tipo1` e `--tipo2`:

```bash
java -jar target/leituracsv.jar dados1.dat dados2.dat --tipo1 csv --tipo2 csv
```

Saída resumida:

```text
RESUMO
----------------------------------------------------------------
  Nomes iguais (idênticos) ........................... 10
  Iguais com grafia diferente ........................ 2
  Iguais com exames/convênios diferentes ............. 1
  Somente no arquivo 1 ............................... 5
  Somente no arquivo 2 ............................... 5
  Semelhantes (possível mesmo nome) .................. 2
  Duplicados no arquivo 1 ............................ 1
  Duplicados no arquivo 2 ............................ 0
----------------------------------------------------------------
 RESULTADO: FORAM ENCONTRADAS DIFERENÇAS
```

### 2. Indicar as colunas manualmente

Se a detecção automática não encontrar a coluna correta:

```bash
java -jar target/leituracsv.jar cadastro.csv funcionarios.xlsx \
    --coluna1 "Nome" --coluna2 "Nome Completo"
```

Também é possível usar o número da coluna (começando em **1**):

```bash
java -jar target/leituracsv.jar a.csv b.csv --coluna1 2 --coluna2 3
```

### 3. Salvar o relatório

```bash
java -jar target/leituracsv.jar arquivo1.csv arquivo2.xlsx --relatorio relatorio.xlsx
```

O formato é escolhido pela extensão: `.xlsx` (uma planilha por aba), `.html` (formatado),
`.csv` (para Excel) ou `.txt`.

#### Relatório XLSX

O arquivo `.xlsx` reproduz as abas exportáveis da janela, cada uma em uma planilha:

| Planilha | Conteúdo |
|---|---|
| **Resumo** | Totais por comparação (iguais, exclusivos, semelhantes, duplicados) e arquivos comparados. |
| **Nomes iguais** | Nomes presentes nos dois arquivos, exames, convênios, situação e data. |
| **Conferência de exames** | Resultado da conferência: nome, exame, feito, motivo e data. |
| **Convênios** | Nome do paciente, exames e convênios de cada arquivo, incluindo exclusivos e sem convênio. |
| **Consolidado** | Uma linha por paciente, com exames coloridos por arquivo, convênios e datas de cada arquivo. |
| **Resultado final** | Pendências do modo congelado: exames/convênios diferentes, exclusivos, semelhantes e duplicados. |
| **Somente no arquivo 1** | Registros exclusivos do primeiro arquivo. |
| **Somente no arquivo 2** | Registros exclusivos do segundo arquivo. |
| **Nomes semelhantes** | Pares de nomes parecidos, com similaridade e data. |
| **Nomes duplicados** | Registros repetidos, com linhas e data. |

A seção **Convênios** também é incluída nas exportações XLSX, HTML, CSV e TXT.

Cada planilha tem cabeçalho destacado, filtro automático, painel congelado e larguras ajustadas.
No **console**, quando o relatório contém mais de um par (por exemplo, `--todas-abas`), é incluída
uma coluna **Comparação** em cada planilha. Na **janela**, a exportação usa a comparação
selecionada, então essa coluna não aparece — igual ao que está na tela.

### 4. Converter PDF em XLSX

```bash
# gera relatorio.xlsx
java -jar target\leituracsv.jar --converter-pdf relatorio.pdf

# escolhe o nome do arquivo de saída
java -jar target\leituracsv.jar --converter-pdf relatorio.pdf relatorio.xlsx
```

Sem o arquivo de saída, o programa usa o mesmo nome do PDF com extensão `.xlsx`. O modo de
conversão **não sobrescreve** um arquivo existente: escolha outro nome ou remova o antigo.

## Opções

| Opção | Descrição |
|---|---|
| `--tipo1 <csv\|xlsx>` | Tipo do arquivo 1 (padrão: detecta pela extensão). |
| `--tipo2 <csv\|xlsx>` | Tipo do arquivo 2 (padrão: detecta pela extensão). |
| `--coluna1 <nome\|número>` | Coluna dos nomes no arquivo 1. Se omitida, é detectada automaticamente. |
| `--coluna2 <nome\|número>` | Coluna dos nomes no arquivo 2. Se omitida, é detectada automaticamente. |
| `--aba1 <nome\|número>` | Aba do arquivo 1, quando ele for XLSX (padrão: primeira). |
| `--aba2 <nome\|número>` | Aba do arquivo 2, quando ele for XLSX (padrão: primeira). |
| `--todas-abas` | Compara todas as abas de cada arquivo XLSX, com resultado separado por aba. |
| `--delimitador <caractere>` | Delimitador dos arquivos CSV (`;`, `,`, tab...). Padrão: detecta. |
| `--encoding <charset>` | Codificação dos arquivos CSV (ex.: `UTF-8`, `ISO-8859-1`). Padrão: detecta. |
| `--limiar <0-1>` | Similaridade mínima para considerar dois nomes "semelhantes" (padrão: `0.88`). Aceita `88` ou `0,88`. |
| `--sem-similaridade` | Desliga a busca por nomes parecidos; compara apenas a forma normalizada. |
| `--mostrar-iguais` | Lista também os nomes idênticos no relatório do terminal, com seus exames e convênios. |
| `--sem-cabecalho1` | Força a primeira linha do arquivo 1 a ser tratada como dado. |
| `--sem-cabecalho2` | Força a primeira linha do arquivo 2 a ser tratada como dado. |
| `--relatorio <arquivo>` | Salva o relatório em `.xlsx`, `.csv`, `.html` ou `.txt`. |
| `-h`, `--ajuda` | Exibe a ajuda completa. |
| `--gui` | Abre a interface gráfica (também é o padrão quando não há argumentos). |
| `--converter-pdf <pdf> [xlsx]` | Converte um PDF em XLSX (modo separado; deve ser o primeiro argumento). |

## Como a comparação funciona

1. **Normalização** — cada nome é convertido para maiúsculas, sem acentos, com pontuação trocada
   por espaço e espaços repetidos removidos:
   - `José  da Silva` → `JOSE DA SILVA`
   - `JOSE DA SILVA` → `JOSE DA SILVA`

2. **Comparação exata pela chave normalizada** — nomes com a mesma chave são considerados iguais.
   Quando a grafia original difere (acento, maiúscula ou espaço), o relatório mostra os dois textos
   em **“Iguais com grafia diferente”**.

3. **Nomes exclusivos** — quem existe só no arquivo 1 aparece em **“Somente no arquivo 1”**;
   quem existe só no arquivo 2 aparece em **“Somente no arquivo 2”**.

4. **Nomes semelhantes** — para os nomes que não coincidiram, o programa calcula a similaridade e
   pareia os melhores pares acima do limiar:
   - `Lucas Pereira` × `Lucas Pereia` → 98,5%
   - `Patrícia Gomes` × `Patricia Gomes de Oliveira` → 90,8%

5. **Exames e convênios** — quando os arquivos possuem colunas de exame e convênio/plano (ou
   categoria), os registros de cada paciente são agrupados. Os conjuntos de exames e de
   convênios dos dois lados são comparados; a coluna **Situação** da aba **Nomes iguais** indica
   exatamente o motivo: **Grafia diferente**, **Exames diferentes**, **Convênios diferentes**,
   **Exames e convênios diferentes** ou uma combinação com a grafia. Vários exames
   do mesmo paciente não são tratados como duplicados.

   ![Coluna Situação detalhada](docs/interface-situacao.png)

6. **Nomes duplicados** — registros repetidos (mesmo nome, exame e convênio) são listados com todas as
   linhas.

7. **Abas** — com `--todas-abas` (ou a opção equivalente na janela), cada aba dos arquivos XLSX
   é comparada separadamente. Abas vazias são ignoradas. As abas são pareadas pelo nome; quando
   os nomes não coincidem, o pareamento é feito pela ordem. Abas sem par são informadas como aviso
   e não entram na comparação. Se um dos arquivos for CSV, ele é comparado com cada aba do outro
   arquivo.

8. **Vários arquivos** — na janela, o **Arquivo 1** é a referência; o Arquivo 2 e os arquivos
   adicionais são comparados com ele. O seletor **Comparação** reúne os resultados de todos os
   pares; o relatório exportado usa a comparação selecionada.

### Comparação por abas na janela

![Resultados por aba](docs/interface-abas.png)

As listas **Aba 1** e **Aba 2** são preenchidas automaticamente com as abas do arquivo XLSX
escolhido. Use os botões **&lt;** e **&gt;** para percorrer as abas e escolher qual será comparada.

Quando **Comparar todas as abas (XLSX)** está marcado, o resultado mostra:

- um seletor **Comparação** com cada par de abas (e, quando há arquivos adicionais, cada par de
  arquivos), indicando quais têm diferenças;
- as abas de detalhe referentes à aba selecionada;
- botões de anterior/próximo para navegar entre os resultados das abas;
- no rodapé, o total de abas comparadas e quantas têm diferenças.

A exportação do relatório usa a **comparação escolhida na janela de exportação**. Antes de
escolher o arquivo, a janela **Exportar relatório** permite escolher qual comparação será
exportada (por exemplo, o resultado anterior ou o novo arquivo no modo congelado) e marcar
quais abas serão incluídas: **Resumo**, **Consolidado**, **Nomes iguais**,
**Conferência de exames**, **Convênios**, **Só no Resultado anterior**,
**Só no <nome do arquivo>**, **Nomes semelhantes**, **Nomes duplicados** e, no modo congelado,
**Resultado final**. Os nomes acompanham os títulos exibidos na tela. No XLSX, cada aba marcada
gera uma planilha; a aba **Consolidado** mantém um exame por linha e a aba **Resultado final**
mantém a lista de pendências.
No console, o relatório inclui todas as abas comparadas.

### Busca e filtros por aba

![Filtro na aba de conferência](docs/interface-filtro.png)

Cada aba de resultado — **Consolidado**, **Nomes iguais**, **Conferência de exames**,
**Convênios**, **Somente no arquivo 1**, **Somente no arquivo 2**, **Nomes semelhantes**,
**Nomes duplicados** e **Resultado final** — tem a barra **Filtrar**:

- digite parte do texto para mostrar apenas as linhas que contêm o termo;
- escolha a coluna em **Todas as colunas** para restringir cada busca;
- use o botão **+** para abrir outra caixa de pesquisa ao lado da existente;
- os filtros são combinados com **E**: a linha precisa atender a todas as caixas;
- o botão **×** remove uma caixa adicional;
- quando as caixas não cabem na largura da janela, a faixa **desliza horizontalmente**
  (barra de rolagem), mantendo todas na mesma linha;
- a contagem **X de Y** mostra quantas linhas estão visíveis;
- **Limpar** (ou `Esc` no campo) limpa os filtros da aba; `Esc` limpa apenas a caixa em foco;
- `Ctrl+F` leva o foco à primeira caixa de pesquisa da aba atual.

O filtro ignora acentos, maiúsculas/minúsculas e pontuação: `torax` encontra `TÓRAX`,
`ana pau` encontra `Ana Paula` e `nao` encontra `Não`. Por exemplo, `Filtrar: torax` **E**
`E: sim` mostra somente os exames de tórax já confirmados.

### Coluna de data

Quando o arquivo tem uma coluna de data — cabeçalhos como `Data`, `Data de Entrada`,
`Data do exame`, `Data do atendimento` ou `Dt` —, ela aparece na **última coluna** de todas
as abas de resultado:

- **Somente no arquivo 1/2** e **Nomes duplicados**: mostram a data do próprio registro.
- **Nomes iguais**, **Nomes semelhantes** e **Conferência de exames**: mostram as datas dos dois lados;
  quando são diferentes, aparecem separadas por ` / ` (por exemplo,
  `16/10/2026 / 18/10/2026`).
- `Data de nascimento`, `DATANASC` e outras datas cadastrais são ignoradas na detecção
  automática. Quando existem `Data de Entrada` e `Data de Saída`, a **Data de Entrada** é usada.
- Se o arquivo não tiver data, a coluna mostra `—`.
- A exportação **XLSX** e o **HTML** recebem a coluna **Data**, e o **CSV** recebe a última coluna `data`.

## Categorias do relatório

| Categoria | Significado |
|---|---|
| Nomes iguais (idênticos) | Mesmo texto (desconsiderando espaços nas pontas). |
| Iguais com grafia diferente | Mesmo nome após normalização, mas com acento/caixa/espaço diferentes. |
| Iguais com exames/convênios diferentes | Mesmo paciente, mas com conjunto de exames ou de convênios diferente entre os arquivos. |
| Somente no arquivo 1 | Nome não encontrado no segundo arquivo. |
| Somente no arquivo 2 | Nome não encontrado no primeiro arquivo. |
| Semelhantes | Pares com alta similaridade, possivelmente a mesma pessoa. |
| Duplicados | Registro repetido (mesmo nome, exame e convênio) dentro do mesmo arquivo. |

## Códigos de saída

| Código | Significado |
|---|---|
| `0` | Nenhuma diferença encontrada. |
| `1` | Diferenças encontradas (exclusivos, grafia diferente, exames/convênios diferentes, semelhantes ou duplicados). |
| `2` | Erro de uso, leitura ou gravação. |

Exemplo de uso em script:

```bash
java -jar target/leituracsv.jar a.csv b.csv --relatorio saida.html
if [ $? -eq 1 ]; then
  echo "Existem diferenças entre os arquivos"
fi
```

## Estrutura do projeto

```text
src/main/java/org/example/
├── Main.java                  ponto de entrada (interface gráfica ou console)
├── Aplicacao.java             fluxo do modo console e códigos de saída
├── cli/                       leitura dos argumentos e ajuda
├── gui/                       janela Swing do comparador
├── servico/                   parâmetros e serviço de comparação compartilhado
├── leitor/                    leitura de CSV/XLSX e detecção de coluna/codificação
├── texto/                     normalização e cálculo de similaridade
├── comparacao/                regras de comparação e modelos do resultado
├── relatorio/                 relatório no terminal e exportação
├── pdf/                       conversão de PDF para XLSX
├── modelo/                    registros, tabelas e tipos de arquivo
└── excecao/                   erros com mensagens amigáveis

src/main/resources/
└── exames/exames-conhecidos.txt   nomes de procedimentos usados no vocabulário
```

## Testes

```powershell
.\mvnw.cmd test
```

No Linux/macOS: `./mvnw test`. Também funciona com `mvn test`, se o Maven estiver instalado.

A validação feita com os arquivos reais de outubro/2026 está documentada em
[docs/VALIDACAO-DADOS-REAIS.md](docs/VALIDACAO-DADOS-REAIS.md), incluindo os modos
normal e congelado, as contagens e os problemas corrigidos.

Os testes cobrem normalização, similaridade, leitura de CSV (incluindo BOM e Windows-1252),
leitura de XLSX, detecção de coluna, tipo de arquivo, comparação entre CSVs, entre planilhas,
junção de vários pares de comparação, conversão de PDF para XLSX, extração de atendimentos
SUS/Rx, reconstrução de tabelas por OCR e o fluxo completo da aplicação.

## Segurança

A validação de segurança, as correções aplicadas e os riscos residuais estão
documentados em [docs/SEGURANCA.md](docs/SEGURANCA.md). Em resumo:

- dependências de execução sem vulnerabilidades conhecidas na base OSV;
- exportação CSV protegida contra injeção de fórmula;
- relatório HTML com conteúdo escapado e CSP;
- cópias temporárias de planilhas criptografadas com **AES-256-GCM**, com chave
  apenas em memória, e apagadas após a leitura; limpeza automática de arquivos
  abandonados na inicialização;
- aviso de confirmação ao sair, com alerta quando há comparação em andamento ou
  resultado aberto;
- nenhuma execução de comandos, acesso a banco ou envio de dados pela rede.

## Limitações

- Exames e convênios são detectados automaticamente pelos cabeçalhos (`Exame`, `Procedimento`,
  `Convênio`, `Plano`, `Operadora` ou `Categoria`). Se os arquivos não tiverem esses cabeçalhos,
  apenas os nomes são comparados. Descrições diferentes para o mesmo procedimento (por exemplo,
  `TORAX` e `RADIOGRAFIA DE TORAX`) são tratadas como exames distintos.
- Compara **dois arquivos por execução** (CSV+CSV, XLSX+XLSX ou CSV+XLSX) no modo console. Na
  janela é possível adicionar mais arquivos, todos comparados com o Arquivo 1.
- Com `--todas-abas`, as abas são pareadas pelo nome e, depois, pela ordem; abas excedentes são
  informadas como aviso e não comparadas.
- Arquivos adicionais na janela usam o tipo pela extensão, a primeira aba e detecção automática da
  coluna; para configurar uma aba/coluna específica, compare o arquivo como Arquivo 2.
- A conversão de PDF funciona com **PDFs que contêm texto** e com **PDFs escaneados** via OCR
  embutido. O OCR pode demorar e introduzir pequenos erros de reconhecimento.
- A detecção de tabelas em PDF é heurística: tabelas sem linhas, células mescladas ou layouts
  complexos podem exigir ajuste manual na planilha gerada.
- A extração de atendimentos SUS/Rx depende do cabeçalho do relatório. Se o layout mudar, o
  programa pode usar a conversão genérica ou precisar de ajuste nas regras.
- O delimitador e a codificação informados valem para os dois arquivos CSV; cada planilha tem
  sua própria aba (`--aba1`/`--aba2`).
- A busca por semelhantes compara cada nome exclusivo do arquivo 1 com cada nome exclusivo do
  arquivo 2; em bases muito grandes (dezenas de milhares de nomes exclusivos) essa etapa pode
  ficar lenta.
- A “linha” informada para CSV é o número do registro (uma linha lógica); se houver campos entre
  aspas ocupando várias linhas físicas, o número pode diferir do visual.

## Solução de problemas

**Os acentos aparecem errados no terminal do Windows.** O terminal pode estar usando uma página de
código diferente da usada pelo Java. Execute `chcp 65001` antes do programa (ou use o terminal do
IntelliJ IDEA / Windows Terminal). Os relatórios `.html`, `.csv` e `.txt` sempre são gravados em UTF-8.

**A coluna de nomes não foi encontrada.** Informe-a manualmente:

```bash
java -jar target/leituracsv.jar a.csv b.xlsx --coluna1 "Nome" --coluna2 "Nome Completo"
```

**A planilha possui várias abas.** Escolha a aba de cada arquivo:

```bash
java -jar target/leituracsv.jar a.xlsx b.xlsx --aba1 "Funcionários" --aba2 "Cadastro"
```

**A planilha está aberta no Excel/LibreOffice.** O programa tenta ler uma cópia temporária
automaticamente, sem alterar o original. Se o aplicativo mantiver um bloqueio que impeça até a
leitura, feche o arquivo (ou salve uma cópia e compare a cópia).

**O CSV usa outro formato.** Força-se o delimitador e/ou a codificação dos dois CSVs:

```bash
java -jar target/leituracsv.jar a.csv b.csv --delimitador ";" --encoding ISO-8859-1
```

**O arquivo não tem extensão .csv/.xlsx.** Informe o tipo explicitamente:

```bash
java -jar target/leituracsv.jar a.dat b.dat --tipo1 csv --tipo2 csv
```
