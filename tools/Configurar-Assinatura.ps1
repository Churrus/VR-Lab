# Use only on your PC. The key/password are never printed, committed, or passed in argv.
$ErrorActionPreference = 'Stop'
$repo = 'Churrus/VR-Lab'
$gh = Get-Command gh.exe -ErrorAction SilentlyContinue
if (!$gh) { throw 'Instale GitHub CLI: winget install --id GitHub.cli -e. Reabra o PowerShell e tente novamente.' }
& $gh.Source auth status -h github.com
if ($LASTEXITCODE -ne 0) {
    & $gh.Source auth login -h github.com --web --git-protocol https
    if ($LASTEXITCODE -ne 0) { throw 'Login no GitHub nao concluido.' }
}
$login = & $gh.Source api user --jq .login
if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel confirmar a conta.' }
Write-Host "Conta GitHub: $login. Repositorio: $repo"
if ((Read-Host 'Confirmar configuracao dos secrets nesse repositorio? Digite SIM') -ne 'SIM') { return }
$list = & $gh.Source secret list --repo $repo --json name
if ($LASTEXITCODE -ne 0) { throw 'Sem acesso aos secrets. Verifique a conta e as permissoes.' }
$names = @($list | ConvertFrom-Json | ForEach-Object { $_.name })
$hasKey = $names -contains 'VRLAB_KEYSTORE_BASE64'
$hasPw = $names -contains 'VRLAB_KEY_PASSWORD'
$dir = Join-Path $env:USERPROFILE 'VRLab-assinatura-privada'
$key = Join-Path $dir 'vrlab.p12'
$pw = Join-Path $dir 'senha.txt'
$b64 = Join-Path $dir 'chave-base64.txt'
if ($hasKey -and $hasPw) {
    Write-Host 'Os dois secrets ja existem. Nenhuma chave foi substituida.'
    if (!(Test-Path $key) -or !(Test-Path $pw)) { Write-Warning 'Localize o backup privado da chave e senha. Nao gere outra chave.' }
    return
}
if ($hasKey -or $hasPw) { throw 'Somente um secret existe. Por seguranca, nao vou substituir nem gerar chaves. Verifique o backup original e configure manualmente o secret que falta.' }
if (!(Test-Path $key) -and !(Test-Path $pw)) { & (Join-Path $PSScriptRoot 'Criar-Assinatura.ps1') }
if (!(Test-Path $key) -or !(Test-Path $pw)) { throw 'Chave ou senha local incompleta. Restaure seu backup antes de continuar.' }
# Regenerate base64 from original key, without printing it.
[IO.File]::WriteAllText($b64,[Convert]::ToBase64String([IO.File]::ReadAllBytes($key)))
function Set-PrivateSecret([string]$name,[string]$file) {
    $proc = Start-Process -FilePath $gh.Source -ArgumentList @('secret','set',$name,'--repo',$repo) -RedirectStandardInput $file -NoNewWindow -Wait -PassThru
    if ($proc.ExitCode -ne 0) { throw "Falha ao cadastrar $name. Preserve a chave local; nao gere outra." }
}
Set-PrivateSecret 'VRLAB_KEYSTORE_BASE64' $b64
Set-PrivateSecret 'VRLAB_KEY_PASSWORD' $pw
Write-Host 'Secrets cadastrados. Guarde a pasta privada em backup seguro.'
Write-Host 'Apos validar a compilacao debug, abra Actions > Compilar VR Lab APK > Run workflow, marque publish e execute na main.'
