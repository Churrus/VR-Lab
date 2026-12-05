# Run locally, never upload the generated private files or share them in chat.
$ErrorActionPreference = 'Stop'
$dir = Join-Path $env:USERPROFILE 'VRLab-assinatura-privada'
$key = Join-Path $dir 'vrlab.p12'
$pwFile = Join-Path $dir 'senha.txt'
if ((Test-Path $key) -or (Test-Path $pwFile)) { throw "Ja existe uma chave ou senha em $dir. Nao crie outra; preserve a original." }
$kt = Get-Command keytool.exe -ErrorAction SilentlyContinue
if ($kt) { $keytool = $kt.Source } else {
    $keytool = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr\bin\keytool.exe'
    if (!(Test-Path $keytool)) { throw 'Instale o JDK 17 (Temurin) ou Android Studio e tente novamente.' }
}
New-Item -ItemType Directory -Path $dir -Force | Out-Null
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
$password = [Convert]::ToBase64String($bytes)
$env:VRLAB_LOCAL_PASSWORD = $password
try {
    & $keytool -genkeypair -keystore $key -storetype PKCS12 -alias vrlab -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=VR Lab' -storepass:env VRLAB_LOCAL_PASSWORD -keypass:env VRLAB_LOCAL_PASSWORD
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel gerar a chave.' }
} finally { Remove-Item Env:VRLAB_LOCAL_PASSWORD -ErrorAction SilentlyContinue }
[IO.File]::WriteAllText($pwFile,$password)
[IO.File]::WriteAllText((Join-Path $dir 'chave-base64.txt'),[Convert]::ToBase64String([IO.File]::ReadAllBytes($key)))
Write-Host "Chave criada em $dir. Guarde a pasta em local privado e com backup."
Write-Host 'No GitHub, Settings > Secrets and variables > Actions > New repository secret:'
Write-Host 'VRLAB_KEYSTORE_BASE64 = conteudo de chave-base64.txt'
Write-Host 'VRLAB_KEY_PASSWORD = conteudo de senha.txt'
Write-Host 'Nao envie estes arquivos ao repositorio nem para outras pessoas.'
