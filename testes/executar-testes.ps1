# Compila e executa os testes do ORIGINAL e do REVISADO.
# Uso (na raiz do repositorio):  powershell -ExecutionPolicy Bypass -File testes\executar-testes.ps1
# Requisitos: JDK 11+ (javac/java). O H2 e copiado do cache do Maven ou baixado do Maven Central.
# Evidencias geradas: evidencias\etapa3\resultado-original.(txt|md) e resultado-revisado.(txt|md)

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)

$javac = (Get-Command javac).Source
$java = Join-Path (Split-Path $javac) 'java.exe'   # mesmo JDK do javac
$h2 = 'testes\lib\h2-2.2.224.jar'
$h2Sha1 = '7bdade27d8cd197d9b5ce9dc251f41d2edc5f7ad'

if (-not (Test-Path $h2)) {
    New-Item -ItemType Directory -Force 'testes\lib' | Out-Null
    $m2 = Join-Path $HOME '.m2\repository\com\h2database\h2\2.2.224\h2-2.2.224.jar'
    if (Test-Path $m2) { Copy-Item $m2 $h2 }
    else { Invoke-WebRequest -UseBasicParsing 'https://repo1.maven.org/maven2/com/h2database/h2/2.2.224/h2-2.2.224.jar' -OutFile $h2 }
}
if ((Get-FileHash $h2 -Algorithm SHA1).Hash.ToLower() -ne $h2Sha1) { throw 'SHA-1 do H2 nao confere' }

if (Test-Path 'build') { Remove-Item -Recurse -Force 'build' }
New-Item -ItemType Directory -Force 'build\original-src', 'build\classes', 'evidencias\etapa3' | Out-Null

# A-18: o original nao compila com o nome original.java; compila-se uma COPIA com o nome da classe.
Copy-Item 'original\original.java' 'build\original-src\AutenticacaoLegada.java'

$fontes = @('build\original-src\AutenticacaoLegada.java') +
    (Get-ChildItem -Recurse 'revisado\src', 'testes' -Filter *.java | Resolve-Path -Relative)

Write-Host '>> Compilando original (copia), revisado e testes...'
& $javac -encoding UTF-8 -Xlint:all -d 'build\classes' -cp $h2 @fontes
if ($LASTEXITCODE -ne 0) { throw 'Falha na compilacao' }

[Console]::OutputEncoding = [Text.Encoding]::UTF8
$cp = "build\classes;$h2"

Write-Host '>> Executando testes do ORIGINAL'
& $java '-Dstdout.encoding=UTF-8' -cp $cp TestesOriginal

Write-Host '>> Executando testes do REVISADO'
& $java '-Dstdout.encoding=UTF-8' -cp $cp TestesRevisado
$codigo = $LASTEXITCODE

Write-Host ''
Write-Host ">> Evidencias em evidencias\etapa3\ (codigo de saida do revisado: $codigo)"
exit $codigo
