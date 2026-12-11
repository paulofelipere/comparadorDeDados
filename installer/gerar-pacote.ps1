param(
    [switch]$SkipBuild,
    [string]$WixDir = ""
)

$ErrorActionPreference = "Stop"
$Raiz = Split-Path -Parent $PSScriptRoot
Set-Location $Raiz

function Escrever($Texto) {
    Write-Host ""
    Write-Host "== $Texto ==" -ForegroundColor Cyan
}

if (-not $SkipBuild) {
    Escrever "Compilando o projeto"
    & "$Raiz\mvnw.cmd" clean package
    if ($LASTEXITCODE -ne 0) {
        throw "A compilacao falhou."
    }
}

$Jar = Join-Path $Raiz "target\leituracsv.jar"
if (-not (Test-Path $Jar)) {
    throw "Jar nao encontrado: $Jar. Execute o build primeiro."
}

$Pacote = Join-Path $Raiz "target\pacote"
$Entrada = Join-Path $Pacote "input"
$Dist = $PSScriptRoot
Remove-Item -Recurse -Force $Pacote -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $Entrada, $Dist | Out-Null
Copy-Item $Jar (Join-Path $Entrada "leituracsv.jar")

# WiX 3.x e necessario para o jpackage gerar MSI no Windows.
if ([string]::IsNullOrWhiteSpace($WixDir)) {
    $Candle = Get-Command candle.exe -ErrorAction SilentlyContinue
    if ($Candle) {
        $WixDir = Split-Path -Parent $Candle.Source
    } elseif (Test-Path (Join-Path $env:TEMP "wix314\candle.exe")) {
        $WixDir = Join-Path $env:TEMP "wix314"
    } else {
        Escrever "Baixando WiX 3.14 para gerar o instalador MSI"
        $ZipWix = Join-Path $env:TEMP "wix314-binaries.zip"
        $DestinoWix = Join-Path $env:TEMP "wix314"
        Invoke-WebRequest -Uri "https://github.com/wixtoolset/wix3/releases/download/wix3141rtm/wix314-binaries.zip" -OutFile $ZipWix -UseBasicParsing
        Remove-Item -Recurse -Force $DestinoWix -ErrorAction SilentlyContinue
        Expand-Archive -Path $ZipWix -DestinationPath $DestinoWix
        $WixDir = $DestinoWix
    }
}
$env:PATH = "$WixDir;$env:PATH"
if (-not (Get-Command candle.exe -ErrorAction SilentlyContinue)) {
    throw "candle.exe nao encontrado. Informe -WixDir com a pasta do WiX 3.x."
}

$Nome = "Comparador de Dados"
$Versao = "2.0"
$Fornecedor = "Paulo Felipe Rezende"
$Descricao = "Comparador de Dados CSV / XLSX"
$Copyright = "(c) 2026 Paulo Felipe Rezende"

$Comum = @(
    "--name", $Nome,
    "--app-version", $Versao,
    "--vendor", $Fornecedor,
    "--description", $Descricao,
    "--copyright", $Copyright,
    "--input", $Entrada,
    "--main-jar", "leituracsv.jar",
    "--main-class", "org.example.Main",
    "--icon", (Join-Path $Raiz "installer\icone.ico"),
    "--resource-dir", (Join-Path $Raiz "installer\wix"),
    "--java-options", "-Dfile.encoding=UTF-8"
)

Escrever "Gerando instalador MSI (para todos os usuarios)"
& jpackage @Comum --type msi --dest $Pacote --win-menu --win-shortcut --win-dir-chooser --win-menu-group $Nome
if ($LASTEXITCODE -ne 0) {
    throw "O jpackage falhou ao gerar o MSI."
}

$MsiGerado = Get-ChildItem $Pacote -Filter "*.msi" | Select-Object -First 1
if (-not $MsiGerado) {
    throw "MSI nao encontrado em $Pacote."
}
$MsiFinal = Join-Path $Dist "Comparador-de-Dados-$Versao-windows-x64.msi"
Move-Item -Force $MsiGerado.FullName $MsiFinal

Escrever "Gerando hashes"
$HashMsi = (Get-FileHash $MsiFinal -Algorithm SHA256).Hash
@(
    "Comparador de Dados $Versao",
    "",
    "$(Split-Path -Leaf $MsiFinal)",
    "SHA-256: $HashMsi"
) | Set-Content -Encoding UTF8 (Join-Path $Dist "SHA256.txt")

@"
Comparador de Dados - CSV / XLSX
Versao $Versao - Pacote para Windows x64

CONTEUDO
- Comparador-de-Dados-$Versao-windows-x64.msi
  Instalador em portugues, com atalhos no menu Iniciar e na area de trabalho.
  A instalacao e para todos os usuarios e requer privilegios de administrador.
  A pasta padrao e C:\Program Files\Comparador de Dados.

- SHA256.txt
  Hash do instalador para conferir a integridade.

REQUISITOS
- Windows 10 ou 11, 64 bits.
- Nao e necessario ter o Java instalado: o runtime vai dentro do pacote.

COMO INSTALAR
1. Execute o arquivo .msi.
2. Confirme a solicitacao de administrador do Windows.
3. Escolha a pasta de instalacao e conclua.
4. Abra pelo atalho "Comparador de Dados".

COMO DESINSTALAR
Configuracoes > Aplicativos > Comparador de Dados > Desinstalar.
"@ | Set-Content -Encoding UTF8 (Join-Path $Dist "LEIA-ME.txt")

Escrever "Concluido"
Get-ChildItem $Dist | Where-Object {
    $_.Name -like "*.msi" -or $_.Name -eq "LEIA-ME.txt" -or $_.Name -eq "SHA256.txt"
} | Select-Object Name, Length, LastWriteTime | Format-Table -AutoSize
