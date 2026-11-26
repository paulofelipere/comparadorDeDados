# Validação com dados reais

**Data:** 26/11/2026  
**Arquivos usados:**

- `RX GERAL - OUTUBRO-26 (1).xlsx`
- `Unit Rx - Produção Sourad - Outubro_26 (6).xlsx`
- `RX GERAL_TOTVS OUTUBRO26.XLSX`

A validação foi feita nos dois modos: **normal (2 arquivos)** e **congelado (2 + 1)**.
Também foram gerados relatórios XLSX, HTML, CSV e TXT para conferir a exportação.

## Leitura dos arquivos

| Arquivo | Registros | Nomes distintos | Exames | Convênios |
|---|---:|---:|---|---|
| RX Geral | 1.024 | 783 | sim | sim |
| Unit Rx | 1.076 | 827 | sim | sim |
| TOTVS | 818 | 807 | **não** | sim |

- Abas e colunas de nomes detectadas corretamente:
  - `Atendimentos` / `Paciente` nos dois primeiros;
  - `Sheet` / `Nome Paciente` no TOTVS.
- O TOTVS não possui coluna de exames, então exames não são comparados nesse modo.

## Modo normal: RX Geral × Unit Rx

| Item | Resultado |
|---|---:|
| Nomes iguais | 744 |
| Iguais com grafia diferente | 10 |
| Iguais com dados diferentes | 744 |
| Só no RX Geral | 52 |
| Só no Unit Rx | 107 |
| Semelhantes | 28 |
| Duplicados | 0 |

- As somas de nomes foram conferidas: `iguais + exclusivos` corresponde aos nomes
  distintos de cada arquivo.
- Todas as linhas apontam para registros existentes nos arquivos originais.
- Os 744 casos de “dados diferentes” vêm de descrições textuais diferentes de exames
  e/ou convênios entre os dois sistemas. A aba **Conferência de exames** aplica
  similaridade para verificar equivalência semântica; a coluna **Situação** usa o
  texto normalizado.

## Modo congelado: resultado anterior × TOTVS

| Item | Resultado |
|---|---:|
| Base congelada | **2.100 registros** |
| Nomes distintos na base | 866 |
| Nomes iguais | 753 |
| Iguais com grafia diferente | 14 |
| Iguais com dados diferentes | 725 |
| Conciliados após `SUS CONTRATO = SUS` | **27** |
| Divergentes | **726** |
| Só no Resultado anterior | **218 registros / 113 nomes** |
| Só no TOTVS | 54 registros / 54 nomes |
| Semelhantes | 43 |
| Duplicados | 8 |
| Total no Resultado final | **1.049** |
| Exames comparados | não |
| Convênios comparados | sim |

> A equivalência `SUS CONTRATO = SUS` foi aplicada. Dos 753 nomes iguais, 27 ficaram
> conciliados, 725 continuam com diferença de dados e 1 tem apenas diferença de grafia;
> total de 726 divergentes. Por isso a aba Resultado final passou de 1.076 para 1.049 linhas.

### Números apurados na validação

A validação apurou o seguinte fechamento:

| Item | Quantidade |
|---|---:|
| Conciliados | 27 |
| Divergentes | 726 |
| Só no anterior (nomes) | 113 |
| Só no novo (nomes) | 54 |
| Semelhantes | 43 |
| Duplicados | 8 |

A aba **Resultado final** lista as pendências com motivo, dados do anterior e do novo arquivo.

### Consolidação dos três arquivos

- **887** pacientes no Consolidado.
- **3** origens.
- Datas presentes apenas nas origens 2 e 3; RX Geral não tem datas preenchidas.
- Cada exame aparece em uma linha.
- Convênios e datas permanecem separados por arquivo.

## Problemas encontrados e corrigidos

### 1. Perda de 4 registros ao congelar a base

A união congelada descartava registros diferentes porque usava uma chave canônica
de exame. Exemplo: dois protocolos distintos de joelho eram tratados como o mesmo.

- Antes: base com **2.096** registros e **216** “só no anterior”.
- Depois: base com **2.100** registros e **218** “só no anterior”.

A união agora preserva exames com descrições diferentes e só remove registros
realmente iguais após normalização de nome, exame, convênio e data.

### 2. Datas equivalentes apareciam duas vezes

`07/10/2026` e `10/7/26` eram exibidas como `07/10/2026 / 10/7/26`.

As datas agora são normalizadas para `dd/MM/yyyy` também nas abas de comparação,
relatórios e exportações.

### 3. Nome inválido de planilha no Excel

A aba **Conferência (n/d)** era exportada como **Conferência (n d)**, porque o Excel
não aceita `/` no nome da planilha. O rótulo passou a ser **Conferência (n.d.)** na
tela e na exportação.

## Exportação validada

Relatório congelado gerado com as abas:

```text
Resumo
Iguais
Conferência (n.d.)
Só no Resultado anterior
Só no RX GERAL_TOTVS
Semelhantes
Duplicados
Consolidado
```

- O Consolidado foi exportado com **887 linhas** e exames em linhas separadas.
- HTML gerado com CSP e sem tags cruas.
- CSV e TXT gerados sem erro.

## Verificações automáticas

Foram executadas **10.974 verificações** de consistência:

- somas de categorias;
- nomes presentes/ausentes;
- linhas de origem;
- pares semelhantes;
- duplicados;
- colunas do Consolidado;
- datas normalizadas;
- abas e conteúdo dos relatórios exportados.

Todas passaram.

## Observações residuais

- O agrupamento de erros de grafia no Consolidado é heurístico. Nesta base, 33 grupos
  foram unidos por similaridade; casos duvidosos devem ser conferidos na aba
  **Semelhantes**.
- A coluna **Situação** compara o texto normalizado de exames e convênios. Descrições
  equivalentes, mas escritas de formas muito diferentes, podem aparecer como
  diferença; use a **Conferência de exames** para a comparação por similaridade.

## Testes do projeto

- **130 testes automatizados** passando.
- Build: **BUILD SUCCESS**.
