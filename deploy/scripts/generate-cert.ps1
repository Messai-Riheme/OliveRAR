# Genere un certificat TLS auto-signe pour localhost (developpement / demonstration).
# Sortie : deploy/nginx/conf/ssl/localhost.crt et localhost.key (la cle privee est ignoree par Git).
$ErrorActionPreference = 'Stop'
$root   = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$sslDir = Join-Path $root 'deploy\nginx\conf\ssl'
New-Item -ItemType Directory -Force $sslDir | Out-Null

$openssl = (Get-Command openssl -ErrorAction SilentlyContinue).Source
if (-not $openssl) { $openssl = 'C:\Program Files\Git\usr\bin\openssl.exe' }
if (-not (Test-Path $openssl)) { throw "openssl introuvable (installez Git for Windows ou OpenSSL)." }

$prev = $ErrorActionPreference; $ErrorActionPreference = 'Continue'   # openssl ecrit sa progression sur stderr
& $openssl req -x509 -newkey rsa:2048 -nodes -sha256 -days 365 `
    -keyout (Join-Path $sslDir 'localhost.key') `
    -out    (Join-Path $sslDir 'localhost.crt') `
    -subj "/C=TN/O=OliveRAR/CN=localhost" `
    -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"
$code = $LASTEXITCODE; $ErrorActionPreference = $prev
if ($code -ne 0) { throw "Echec de la generation du certificat." }
Write-Host "Certificat genere dans $sslDir" -ForegroundColor Green
