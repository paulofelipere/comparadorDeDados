# Validação de segurança

**Data:** 10/12/2026  
**Escopo:** código-fonte Java, dependências Maven e arquivos lidos/gerados pelo
**Comparador de Dados — CSV / XLSX**.

## Resumo

| Item | Resultado |
|---|---|
| Vulnerabilidades conhecidas nas dependências de execução | **0** em 37 artefatos |
| Dependências atualizadas | Log4j, PDFBox, BouncyCastle, Gson e commons-lang3 |
| Injeção de fórmula no CSV | Corrigida e coberta por teste |
| Injeção de HTML/JavaScript no relatório | Conteúdo escapado + CSP no HTML |
| Execução de comandos externos | Não existe no código |
| Desserialização Java / SQL | Não utilizados |
| Envio de dados pela rede | Não existe; arquivos são processados localmente |
| Criptografia das cópias temporárias | **AES-256-GCM**, chave apenas em memória |
| Testes automatizados | **151** passando, 0 falhas |
| Conexões de rede observadas em execução | **Nenhuma** conexão remota |

A validação foi feita por revisão do código, análise das dependências com a base
[OSV](https://osv.dev/) e testes automatizados. Não substitui um teste de intrusão
em ambiente real, mas cobre os riscos usuais de um aplicativo desktop que lê
planilhas, CSVs e PDFs.

## Correções aplicadas

### 1. Dependências vulneráveis

Atualizadas no `pom.xml`:

| Dependência | Antes | Depois | Observação |
|---|---|---|---|
| `log4j-core` / `log4j-api` | 2.24.3 | **2.26.1** | 5 avisos corrigidos |
| BouncyCastle (`bcprov`, `bcpkix`, `bcutil`, `bcmail`) | 1.69 | **1.87** | 4–5 avisos corrigidos |
| PDFBox / FontBox | 2.0.24 | **2.0.37** | última versão da linha 2.0 |
| Gson | 2.8.7 | **2.15.0** | 1 aviso corrigido |
| commons-lang3 | 3.16.0 | **3.22.0** | 1 aviso corrigido |

As versões antigas de BouncyCastle, Gson e commons-lang3 vinham do Tabula e do
POI. Foram excluídas do Tabula e substituídas pelas versões corrigidas.

### 2. Injeção de fórmula no CSV

Campos exportados para CSV que começam com `=`, `+`, `-`, `@`, tabulação ou
quebra de linha recebem um apóstrofo (`'`) no início. Assim, ao abrir o arquivo
no Excel ou LibreOffice, o conteúdo é tratado como texto e não como fórmula.

O XLSX não é afetado: os valores são gravados como texto (`setCellValue(String)`),
não como fórmula.

Testes: `relatorioCsvNeutralizaInjecaoDeFormula` e
`relatorioCsvNeutralizaFormulaComEspacosETabulacao`.

### 3. Relatório HTML

O conteúdo das células já era escapado (`&`, `<`, `>`, `"`, `'`). Foi adicionada
uma política de segurança de conteúdo (CSP) que bloqueia scripts e qualquer
carregamento externo:

```html
<meta http-equiv="Content-Security-Policy"
      content="default-src 'none'; style-src 'unsafe-inline'">
```

Teste: `relatorioHtmlEscapaConteudoDoArquivo`.

### 4. Abertura do LinkedIn e do GitHub

Os links só são abertos se forem `https://` e o domínio for o esperado:
`linkedin.com` (ou subdomínio) para o LinkedIn e `github.com` (ou subdomínio)
para o GitHub. Qualquer outro valor é recusado com aviso.

### 5. Arquivos temporários

- A cópia usada para ler XLSX bloqueado pelo Excel é apagada logo após a leitura
  e também marcada para exclusão ao encerrar a JVM.
- Na inicialização, o programa remove cópias de sessões já encerradas (o PID do
  processo fica no nome do arquivo). Arquivos de versões antigas, sem PID, são
  removidos após uma hora. Cópias de outra instância em execução são preservadas.
- O diretório de dados do Tesseract (OCR) e os arquivos `.traineddata` são
  marcados para exclusão ao encerrar.

### 6. Aviso de saída

Ao fechar a janela pelo botão **X**, por **Alt+F4**, pelo menu **Arquivo → Sair** ou
por **Ctrl+Q**, o programa pede confirmação. A mensagem muda conforme o estado:

- **Comparação em andamento:** avisa que o processamento será interrompido.
- **Resultado aberto:** avisa que o resultado será fechado e que relatórios não
  exportados serão perdidos.
- **Sem resultado:** pergunta apenas se deseja fechar o programa.

O botão padrão é **Cancelar**, para evitar fechamento acidental. A confirmação é
uma medida de usabilidade; ela não protege contra encerramento forçado do processo.

### 7. Criptografia das cópias temporárias

Quando uma planilha está aberta no Excel/LibreOffice e precisa ser lida por uma
cópia temporária, o conteúdo é gravado com **AES-256-GCM**. A chave é aleatória,
gerada a cada execução e mantida **apenas em memória** — não há senha nem chave
persistida em disco.

- O arquivo temporário contém apenas o texto cifrado.
- A decifragem acontece em memória, durante a leitura.
- A cópia é apagada logo após o uso.
- Se o programa for encerrado abruptamente, o arquivo restante continua cifrado e
  é removido pela limpeza automática na próxima inicialização.
- Relatórios exportados **não** são criptografados; continuam compatíveis com
  Excel, navegador e outros programas.

Teste: `CriptografiaTemporariosTest`.

## Controles verificados

- **Sem execução de comandos:** não há `Runtime.exec` nem `ProcessBuilder`.
- **Sem desserialização:** não há `ObjectInputStream` nem leitura de objetos
  serializados.
- **Sem SQL:** o programa não acessa banco de dados.
- **Sem rede:** não há `HttpClient`, sockets ou download de conteúdo. As únicas
  aberturas de navegador são os links fixos do LinkedIn e do GitHub, validados
  por protocolo e domínio.
- **Sem path traversal:** os caminhos vêm do seletor de arquivos do sistema e são
  usados apenas para ler/gravar o arquivo escolhido.
- **Leitura de XLSX:** o Apache POI 5.4.1 usa limites padrão contra *zip bombs* e
  não carrega DTDs externos (proteção contra XXE).
- **Gravação de relatórios:** só ocorre no caminho escolhido pelo usuário, com
  confirmação antes de substituir um arquivo existente.
- **Abertura de arquivos locais:** `Desktop.open` é usado apenas no arquivo que o
  usuário acabou de salvar/converter.
- **Cópias temporárias criptografadas:** a cópia usada para ler planilhas bloqueadas
  é gravada com AES-256-GCM e só pode ser decifrada pelo processo que a criou.

## Riscos residuais

1. **Consumo de recursos com arquivos maliciosos ou muito grandes.** Um PDF com
   muitas páginas é renderizado a 300 DPI para OCR, e planilhas enormes são
   carregadas em memória. Isso pode causar lentidão ou falta de memória. Para
   arquivos de origem desconhecida, processe em uma máquina separada e acompanhe
   o uso de memória.
2. **Cópias temporárias.** Se o programa for encerrado abruptamente, uma cópia
   criptografada de uma planilha bloqueada pode permanecer na pasta temporária até a
   próxima inicialização, quando a limpeza automática a remove. O conteúdo não fica
   legível sem a chave em memória do processo. Se o programa não voltar a ser
   executado, o arquivo cifrado continua no disco; limpe a pasta temporária
   periodicamente.
3. **Dados sensíveis.** Os relatórios gerados podem conter nomes de pacientes e
   exames. O processamento é local, mas os arquivos exportados devem ser
   armazenados e compartilhados conforme a LGPD.
4. **Jar não assinado.** Ao distribuir o `leituracsv.jar`, confira o hash e evite
   executá-lo a partir de pastas não confiáveis.
5. **Atualizações do Java e do sistema operacional** continuam sendo
   responsabilidade do ambiente onde o programa é executado.

## Como reproduzir a validação

```powershell
# Testes automatizados
.\mvnw.cmd test

# Dependências efetivamente empacotadas
.\mvnw.cmd dependency:tree -Dscope=runtime
```

As versões foram consultadas individualmente na API do OSV
(`https://api.osv.dev/v1/query`, ecossistema Maven). Na data desta validação,
os 37 artefatos de execução não apresentaram vulnerabilidades conhecidas.

### Resultado da última execução (10/12/2026)

- **Testes:** 151 executados, 0 falhas.
- **Criptografia:** cópias temporárias em AES-256-GCM com chave apenas em memória,
  cobertas por `CriptografiaTemporariosTest`.
- **Dependências:** 37 artefatos de runtime distintos consultados no OSV; 0
  vulnerabilidades conhecidas.
- **Rede:** uma comparação CSV + CSV e uma conversão de PDF de 57 páginas foram
  monitoradas; nenhuma conexão TCP remota foi observada.
- **Revisão estática:** não há `Runtime.exec`, `ProcessBuilder`,
  `ObjectInputStream`, JDBC, sockets, clientes HTTP, `openStream` ou
  desserialização.
- **Injeção de fórmula, HTML e links:** cobertas pelos testes automatizados
  (`relatorioCsvNeutralizaInjecaoDeFormula`,
  `relatorioCsvNeutralizaFormulaComEspacosETabulacao`,
  `relatorioHtmlEscapaConteudoDoArquivo` e `JanelaComparadorLinkTest`).
