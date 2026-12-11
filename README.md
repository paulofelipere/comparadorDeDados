# Comparador de Dados — CSV / XLSX

**Versão 2.0**

Aplicativo desktop em **Java 21 + Swing** para comparar nomes de pacientes ou
registros entre arquivos **CSV** e **XLSX**. O programa também compara exames e
convênios, gera relatórios e converte PDF em XLSX.

![Tela inicial](docs/interface-base.png)

## Como funciona

O fluxo principal usa um **arquivo-base**:

1. Escolha o **arquivo-base**.
2. Escolha dois arquivos para comparar com ele. Cada um abre em uma **janela
   própria**.
3. Quando as duas comparações terminarem, abra o **consolidado dos três
   arquivos**.

## Principais recursos

- Comparação de nomes ignorando acentos, maiúsculas/minúsculas e espaços extras.
- Detecção de nomes parecidos e duplicados.
- Comparação de **exames** e **convênios**, com aba de conferência.
- Comparação de todas as abas de planilhas XLSX.
- Abas de resultado: **Consolidado**, **Nomes iguais**, **Conferência de exames**,
  **Convênios**, **Só no arquivo 1/2**, **Nomes semelhantes**, **Nomes duplicados**
  e **Resultado final** no modo congelado.
- Exportação em **XLSX**, **HTML**, **CSV** e **TXT**.
- Conversão de **PDF para XLSX**, incluindo OCR para PDFs escaneados.
- Processamento **100% local**.
- Cópias temporárias de planilhas criptografadas com **AES-256-GCM**.

## Requisitos

- **Windows 10/11 64 bits** para usar o instalador.
- **Java 21 ou superior** para executar o `.jar`.
- O Maven Wrapper já está incluído no projeto.

## Compilar e executar

```powershell
.\mvnw.cmd clean package
java -jar target\leituracsv.jar
```

Para abrir a interface:

```powershell
java -jar target\leituracsv.jar --gui
```

Também é possível abrir já com os três arquivos:

```powershell
java -jar target\leituracsv.jar --gui base.xlsx arquivo1.xlsx arquivo2.xlsx
```

## Modo console

Compara dois arquivos e pode gerar o relatório:

```powershell
java -jar target\leituracsv.jar arquivo1.csv arquivo2.xlsx --relatorio relatorio.xlsx
```

Use `--ajuda` para ver todas as opções.

## Conversão de PDF

Pela interface: **Ferramentas → Converter PDF em XLSX...**

Pela linha de comando:

```powershell
java -jar target\leituracsv.jar --converter-pdf entrada.pdf saida.xlsx
```

## Relatórios

O formato é escolhido pela extensão:

- `.xlsx` — uma planilha por aba;
- `.html` — visualização no navegador;
- `.csv` — dados para outra ferramenta;
- `.txt` — texto simples.

## Segurança

- Nenhuma conexão com a internet.
- Cópias temporárias de planilhas usam **AES-256-GCM**, com chave apenas em
  memória.
- Relatórios exportados não são criptografados.
- Detalhes em [docs/SEGURANCA.md](docs/SEGURANCA.md).

### Smart App Control

O executável não é assinado digitalmente. Em computadores com **Smart App
Control** ativo, o Windows pode bloquear o programa.

Alternativas:

1. Desativar o Smart App Control; ou
2. Executar pelo Java incluído no pacote:

```powershell
& "C:\Program Files\Comparador de Dados\runtime\bin\javaw.exe" `
  -jar "C:\Program Files\Comparador de Dados\app\leituracsv.jar"
```

## Testes

```powershell
.\mvnw.cmd test
```

A suíte atual tem **151 testes automatizados**.

## Instalador

O instalador é gerado em:

```text
installer\Comparador-de-Dados-2.0-windows-x64.msi
```

## Documentação completa

- [Manual completo](docs/MANUAL.md)
- [Documentação em PDF](docs/documentacao.pdf)
- [Segurança](docs/SEGURANCA.md)
- [Validação com dados reais](docs/VALIDACAO-DADOS-REAIS.md)
