# Arrete proprement l'instance Nginx lancee par start-nginx.ps1.
param([string]$NginxExe = $(if ($env:NGINX_HOME) { Join-Path $env:NGINX_HOME 'nginx.exe' } else { 'C:\nginx-1.28.3\nginx.exe' }))
$root   = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$prefix = Join-Path $root 'deploy\nginx'
& $NginxExe -p "$prefix\" -c conf/nginx.conf -s quit
Write-Host "Signal d'arret envoye a Nginx." -ForegroundColor Yellow
