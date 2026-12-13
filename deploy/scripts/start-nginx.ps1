# Demarre Nginx avec la configuration du depot (prefixe = deploy/nginx).
# Prerequis : build du front (npm run build), certificat (generate-cert.ps1), backend sur 127.0.0.1:8080.
param([string]$NginxExe = $(if ($env:NGINX_HOME) { Join-Path $env:NGINX_HOME 'nginx.exe' } else { 'C:\nginx-1.28.3\nginx.exe' }))
$ErrorActionPreference = 'Stop'
$root   = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$prefix = Join-Path $root 'deploy\nginx'

# Nginx exige que ces dossiers existent deja
New-Item -ItemType Directory -Force (Join-Path $prefix 'temp'), (Join-Path $prefix 'logs') | Out-Null

if (-not (Test-Path $NginxExe)) { throw "nginx.exe introuvable : $NginxExe (utilisez -NginxExe ou la variable NGINX_HOME)." }
if (-not (Test-Path (Join-Path $prefix 'conf\ssl\localhost.crt'))) { & (Join-Path $PSScriptRoot 'generate-cert.ps1') }
if (-not (Test-Path (Join-Path $root 'OliveRAR-Front\dist\OliveRAR\browser\index.csr.html'))) {
    Write-Warning "Build du front absent : lancez 'npm run build' dans OliveRAR-Front."
}

# nginx -t ecrit son verdict sur stderr : on neutralise l'arret sur erreur le temps du test
$prev = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
& $NginxExe -p "$prefix\" -c conf/nginx.conf -t 2>&1 | Out-Null
$code = $LASTEXITCODE; $ErrorActionPreference = $prev
if ($code -ne 0) { throw "Configuration Nginx invalide." }

Start-Process -FilePath $NginxExe -ArgumentList @('-p', "$prefix\", '-c', 'conf/nginx.conf') -WindowStyle Hidden
Start-Sleep -Seconds 1
Write-Host "Nginx demarre :  https://localhost:8443  (HTTP 8000 -> redirige vers HTTPS)" -ForegroundColor Green
