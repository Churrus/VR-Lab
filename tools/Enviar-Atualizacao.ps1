# Upload only the explicit V0.4.0 patch files, in a single non-forced commit.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$git = Get-Command git.exe -ErrorAction SilentlyContinue
if (!$git) { throw 'Instale Git for Windows (https://git-scm.com/download/win) e tente novamente.' }
function Git-Run { & $git.Source @args; if ($LASTEXITCODE -ne 0) { throw "Git falhou: $($args -join ' ')" } }
$files = @(
 'README.md', 'app/build.gradle',
 'app/src/main/java/br/com/vrlab/Config.java', 'app/src/main/java/br/com/vrlab/MainActivity.java',
 'app/src/main/java/br/com/vrlab/VRView.java', 'app/src/main/java/br/com/vrlab/PanelGeometry.java',
 'app/src/main/java/br/com/vrlab/BrowserPanel.java', 'tests/WindowLayoutTest.java',
 'app/src/main/AndroidManifest.xml', 'app/src/main/java/br/com/vrlab/AndroidPanel.java',
 'app/src/main/java/br/com/vrlab/AppBridge.java', 'app/src/main/aidl/br/com/vrlab/IAppBridge.aidl',
 'tools/Enviar-Atualizacao.ps1'
)
foreach ($f in $files) { if (!(Test-Path -LiteralPath (Join-Path $root $f) -PathType Leaf)) { throw "Arquivo faltando: $f. Extraia o ZIP completo." } }
$dir = Join-Path $env:TEMP ('vrlab-update-'+[Guid]::NewGuid().ToString('N'))
Write-Host 'Clonando Churrus/VR-Lab em uma pasta temporaria...'
Git-Run clone --branch main --single-branch https://github.com/Churrus/VR-Lab.git $dir
Push-Location $dir
try {
    # Verify the expected tested baseline, rather than overwrite a later version.
    $version = Get-Content -Raw app/build.gradle
    if ($version -notmatch "versionName\s+'0\.3\.1'" -and $version -notmatch "versionName\s+'0\.4\.0'") { throw 'A versao do repositorio nao e 0.3.1/0.4.0; nao sobrescreva sem revisar.' }
    foreach ($f in $files) {
        $to = Join-Path $dir $f
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $to) | Out-Null
        Copy-Item -LiteralPath (Join-Path $root $f) -Destination $to -Force
        Git-Run add -- $f
    }
    Git-Run diff --cached --stat
    & $git.Source diff --cached --quiet
    if ($LASTEXITCODE -eq 0) { Write-Host 'O repositorio ja esta atualizado.'; return }
    if ($LASTEXITCODE -ne 1) { throw 'Falha ao comparar arquivos.' }
    $confirm = Read-Host 'Enviar estes arquivos para Churrus/VR-Lab main? Digite SIM'
    if ($confirm -ne 'SIM') { Write-Host 'Envio cancelado.'; return }
    Git-Run commit -m 'VR Lab v0.4.0 - launcher Android experimental'
    Git-Run push origin main
    Write-Host 'Envio concluido. Confira https://github.com/Churrus/VR-Lab/actions'
} finally { Pop-Location; Write-Host "Copia local preservada em $dir" }
